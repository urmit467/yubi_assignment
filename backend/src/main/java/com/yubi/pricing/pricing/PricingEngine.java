package com.yubi.pricing.pricing;

import com.yubi.pricing.daycount.DayCountFraction;
import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.model.TermSheet;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Deterministic fixed-point pricing path.
 *
 * Dirty price:
 *   P = (1 + y/f)^(-w) * sum(c_i * df^i),  df = 1/(1 + y/f)
 *
 * The fractional first-period stub is isolated into one binomial-series
 * evaluation; integer periods use repeated multiplication (powu chain). No
 * {@code double}, no wall-clock, no RNG - time is an explicit input.
 */
public final class PricingEngine {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal STUB_TOL = new BigDecimal("0.000000000000000001"); // 1e-18

    private PricingEngine() {
    }

    /**
     * Dirty (invoice) price from a periodically-compounded yield, street convention.
     * @throws IllegalArgumentException ZeroFrequency / MathDomain
     */
    public static BigDecimal dirtyPrice(List<CashFlow> flows, LocalDate settle, BigDecimal y, int freq) {
        if (freq == 0) {
            throw new IllegalArgumentException("ZeroFrequency");
        }
        List<CashFlow> live = flows.stream().filter(c -> c.date().isAfter(settle)).toList();
        if (live.isEmpty()) {
            return BigDecimal.ZERO;
        }

        CashFlow first = live.get(0);
        BigDecimal numDays = BigDecimal.valueOf(ChronoUnit.DAYS.between(settle, first.date()));
        BigDecimal denDays = BigDecimal.valueOf(ChronoUnit.DAYS.between(first.accrualStart(), first.accrualEnd()));
        if (denDays.signum() == 0) {
            throw new IllegalArgumentException("MathDomain");
        }
        BigDecimal w = numDays.divide(denDays, MC); // fraction of first coupon period remaining

        BigDecimal f = BigDecimal.valueOf(freq);
        BigDecimal yOverF = y.divide(f, MC);
        BigDecimal base = BigDecimal.ONE.add(yOverF, MC);
        if (base.signum() <= 0) {
            throw new IllegalArgumentException("MathDomain");
        }

        // Stub discount factor: (1 + y_over_f)^(-w) via binomial series.
        BigDecimal stubDf = binomialPowOnePlusX(yOverF, w.negate());

        // Integer-period discount factor df = 1 / (1 + y_over_f).
        BigDecimal df = BigDecimal.ONE.divide(base, MC);

        // sum(c_i * df^i), i = 0, 1, 2, ... (integer powers via multiply chain).
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal dfPower = BigDecimal.ONE;
        for (CashFlow cf : live) {
            total = total.add(cf.amount().multiply(dfPower, MC), MC);
            dfPower = dfPower.multiply(df, MC);
        }

        return stubDf.multiply(total, MC);
    }

    /**
     * Accrued interest from the start of the current accrual period to settlement.
     * @throws IllegalArgumentException SettleAfterMaturity
     */
    public static BigDecimal accrued(List<CashFlow> flows, LocalDate settle, TermSheet ts) {
        CashFlow cf = flows.stream().filter(c -> c.date().isAfter(settle)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("SettleAfterMaturity"));
        BigDecimal yf = DayCountFraction.yearFraction(ts.dayCount(), cf.accrualStart(), settle, cf.accrualEnd(), ts.frequency());
        BigDecimal amt = ts.couponRate().multiply(yf, MC).multiply(BigDecimal.valueOf(100), MC);
        return amt.signum() < 0 ? BigDecimal.ZERO : amt; // defensive: never negative
    }

    /** Clean price = dirty price - accrued interest. */
    public static BigDecimal cleanPrice(List<CashFlow> flows, LocalDate settle, BigDecimal y, int freq, TermSheet ts) {
        return dirtyPrice(flows, settle, y, freq).subtract(accrued(flows, settle, ts));
    }

    /**
     * Solve yield from a target dirty price. Monotonic capped bisection over
     * [-5%, 100%] - fully deterministic (fixed iteration cap, no line-search).
     * @throws IllegalArgumentException NotConverged
     */
    public static BigDecimal solveYield(List<CashFlow> flows, LocalDate settle, BigDecimal targetDirty, int freq) {
        BigDecimal lo = new BigDecimal("-0.05");
        BigDecimal hi = BigDecimal.ONE;
        BigDecimal tol = new BigDecimal("0.0000000001"); // 1e-10

        BigDecimal mid = lo.add(hi).divide(BigDecimal.valueOf(2), MC);
        for (int i = 0; i < 200; i++) {
            mid = lo.add(hi).divide(BigDecimal.valueOf(2), MC);
            BigDecimal p = dirtyPrice(flows, settle, mid, freq);
            if (p.subtract(targetDirty).abs().compareTo(tol) < 0) {
                return mid;
            }
            // Price decreases as yield rises.
            if (p.compareTo(targetDirty) > 0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        // Final acceptance with a looser tolerance so well-posed inputs still answer.
        BigDecimal p = dirtyPrice(flows, settle, mid, freq);
        if (p.subtract(targetDirty).abs().compareTo(new BigDecimal("0.0001")) < 0) {
            return mid;
        }
        throw new IllegalArgumentException("NotConverged");
    }

    /** Yield implied by a clean price: dirty = clean + accrued, then solve. */
    public static BigDecimal impliedYieldFromClean(List<CashFlow> flows, LocalDate settle, BigDecimal clean,
                                                   int freq, TermSheet ts) {
        BigDecimal a = accrued(flows, settle, ts);
        BigDecimal target = clean.add(a);
        return solveYield(flows, settle, target, freq);
    }

    /**
     * Compute (1 + x)^a using the binomial series, valid for |x| < 1.
     * Truncates when the term magnitude falls below 1e-18.
     */
    private static BigDecimal binomialPowOnePlusX(BigDecimal x, BigDecimal a) {
        BigDecimal xAbs = x.abs();
        if (xAbs.compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalArgumentException("MathDomain");
        }
        BigDecimal result = BigDecimal.ONE;
        BigDecimal term = BigDecimal.ONE; // term_0 = 1
        for (int k = 1; k <= 200; k++) {
            BigDecimal aMinus = a.subtract(BigDecimal.valueOf(k - 1), MC);
            term = term.multiply(x, MC).multiply(aMinus, MC).divide(BigDecimal.valueOf(k), MC);
            result = result.add(term, MC);
            if (term.abs().compareTo(STUB_TOL) < 0) {
                break;
            }
        }
        return result;
    }
}
