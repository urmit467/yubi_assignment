package com.yubi.pricing.risk;

import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.model.Risk;
import com.yubi.pricing.pricing.PricingEngine;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.List;

/** Rate sensitivity from symmetric bump-and-reprice (+/- 1 bp). */
public final class RiskCalculator {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal BP = new BigDecimal("0.0001"); // 1 bp

    private RiskCalculator() {
    }

    public static Risk risk(List<CashFlow> flows, LocalDate settle, BigDecimal y, int freq) {
        BigDecimal p0 = PricingEngine.dirtyPrice(flows, settle, y, freq);
        if (p0.signum() == 0) {
            throw new IllegalArgumentException("MathDomain");
        }
        BigDecimal pu = PricingEngine.dirtyPrice(flows, settle, y.add(BP, MC), freq);
        BigDecimal pd = PricingEngine.dirtyPrice(flows, settle, y.subtract(BP, MC), freq);

        BigDecimal modDuration = pd.subtract(pu)
                .divide(BigDecimal.valueOf(2).multiply(p0, MC).multiply(BP, MC), MC);
        BigDecimal convexity = pu.add(pd).subtract(BigDecimal.valueOf(2).multiply(p0, MC))
                .divide(p0.multiply(BP).multiply(BP, MC), MC);
        BigDecimal dv01 = pd.subtract(pu).divide(BigDecimal.valueOf(2), MC).divide(BigDecimal.valueOf(100), MC);

        return new Risk(modDuration, convexity, dv01);
    }
}
