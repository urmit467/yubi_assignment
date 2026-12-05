package com.yubi.pricing.daycount;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Year fraction between two dates under a day-count convention.
 *
 * All arithmetic is fixed-point {@link BigDecimal} (DECIMAL128) so results are
 * bit-replayable - no {@code double}, no transcendental functions.
 */
public final class DayCountFraction {
    private static final MathContext MC = MathContext.DECIMAL128;

    private DayCountFraction() {
    }

    public static BigDecimal yearFraction(DayCount dc, LocalDate d1, LocalDate d2,
                                          LocalDate periodEnd, int freq) {
        BigDecimal days = BigDecimal.valueOf(ChronoUnit.DAYS.between(d1, d2));

        return switch (dc) {
            case Act360 -> days.divide(BigDecimal.valueOf(360), MC);
            case Act365F -> days.divide(BigDecimal.valueOf(365), MC);
            case Thirty360US -> thirty360Us(d1, d2);
            case Thirty360E -> thirty360E(d1, d2);
            case ActActIcma -> {
                if (periodEnd == null) {
                    throw new IllegalArgumentException("MissingPeriod");
                }
                int step = 12 / freq;
                LocalDate ps = periodEnd.minusMonths(step);
                BigDecimal periodDays = BigDecimal.valueOf(ChronoUnit.DAYS.between(ps, periodEnd));
                if (periodDays.signum() == 0) {
                    throw new IllegalArgumentException("MathDomain");
                }
                yield days.divide(periodDays.multiply(BigDecimal.valueOf(freq), MC), MC);
            }
        };
    }

    private static BigDecimal thirty360Us(LocalDate d1, LocalDate d2) {
        int dd1 = d1.getDayOfMonth();
        int dd2 = d2.getDayOfMonth();
        boolean adjusted = false;
        if (dd1 == 31) {
            dd1 = 30;
            adjusted = true;
        }
        // NASD 30/360: if d2 is the last day of February and d1 was adjusted to 30,
        // set d2 to 30 as well.
        if (adjusted && d2.getMonthValue() == 2 && dd2 == d2.lengthOfMonth()) {
            dd2 = 30;
        }
        if (dd2 == 31 && dd1 == 30) {
            dd2 = 30;
        }
        BigDecimal n = BigDecimal.valueOf(
                360L * (d2.getYear() - d1.getYear())
                        + 30L * (d2.getMonthValue() - d1.getMonthValue())
                        + (dd2 - dd1));
        return n.divide(BigDecimal.valueOf(360), MC);
    }

    private static BigDecimal thirty360E(LocalDate d1, LocalDate d2) {
        int dd1 = Math.min(d1.getDayOfMonth(), 30);
        int dd2 = Math.min(d2.getDayOfMonth(), 30);
        BigDecimal n = BigDecimal.valueOf(
                360L * (d2.getYear() - d1.getYear())
                        + 30L * (d2.getMonthValue() - d1.getMonthValue())
                        + (dd2 - dd1));
        return n.divide(BigDecimal.valueOf(360), MC);
    }
}
