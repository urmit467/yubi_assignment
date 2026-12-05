package com.yubi.pricing.model;

import java.math.BigDecimal;

/** Rate sensitivity from symmetric bump-and-reprice. */
public record Risk(
        BigDecimal modDuration, // % price change per 1.00 yield change
        BigDecimal convexity, // % price change per 1.00 yield change squared
        BigDecimal dv01 // price change per 1 bp per 1 face
) {
}
