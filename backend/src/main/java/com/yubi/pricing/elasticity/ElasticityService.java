package com.yubi.pricing.elasticity;

import com.yubi.pricing.model.ElasticityModel;
import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Lerner-style optimal quote from demand elasticity.
 *
 * (P - MC) / P = -1 / epsilon  =>  P = MC / (1 + 1/epsilon)
 *
 * Requires |epsilon| > 1 (elastic demand). For inelastic demand the quote is
 * floored at fair value plus the policy minimum edge.
 */
public final class ElasticityService {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal ONE_THRESHOLD = new BigDecimal("-1");

    private ElasticityService() {
    }

    public static BigDecimal optimalQuote(BigDecimal fairValue, ElasticityModel model, BigDecimal minEdge) {
        BigDecimal markup;
        if (model.epsilon().compareTo(ONE_THRESHOLD) < 0) { // |epsilon| > 1 (elastic)
            BigDecimal denom = ONE.add(ONE.divide(model.epsilon(), MC), MC);
            if (denom.signum() == 0) {
                throw new IllegalArgumentException("MathDomain");
            }
            markup = fairValue.divide(denom, MC);
        } else { // inelastic: |epsilon| <= 1
            markup = fairValue.add(minEdge, MC);
        }
        BigDecimal floor = fairValue.add(minEdge, MC);
        return markup.compareTo(floor) >= 0 ? markup : floor;
    }
}
