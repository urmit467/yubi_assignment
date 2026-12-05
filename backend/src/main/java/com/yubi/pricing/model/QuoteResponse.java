package com.yubi.pricing.model;

/** Response for an elasticity-based client quote. */
public record QuoteResponse(
        String isin,
        String fairValue,
        String quote,
        ElasticityModel elasticityModel
) {
}
