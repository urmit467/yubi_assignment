package com.yubi.pricing.model;

import java.math.BigDecimal;

/**
 * Versioned offline elasticity estimate. `epsilon` is the demand elasticity
 * (log-log coefficient, expected negative); only versioned parameters are
 * loaded online to preserve determinism.
 */
public record ElasticityModel(int version, BigDecimal epsilon) {
}
