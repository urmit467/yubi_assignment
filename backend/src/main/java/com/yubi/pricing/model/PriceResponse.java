package com.yubi.pricing.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/** Response for a single instrument price. */
public record PriceResponse(
        String isin,
        String cleanPrice,
        String dirtyPrice,
        String accrued,
        @JsonProperty("yield") BigDecimal yield_,
        String modDuration,
        String convexity,
        String dv01,
        AuditRecord audit
) {
}
