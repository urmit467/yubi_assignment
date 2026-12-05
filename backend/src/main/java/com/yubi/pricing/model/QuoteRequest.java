package com.yubi.pricing.model;

import java.math.BigDecimal;

/** Request for an elasticity-based client quote. */
public record QuoteRequest(
        String isin,
        BigDecimal fairValue,
        BigDecimal epsilon,
        BigDecimal minEdge
) {
}
