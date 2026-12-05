package com.yubi.pricing.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/** Request to price a single instrument. */
public record PriceRequest(
        String isin,
        String settle,
        @JsonProperty("yield") BigDecimal yield_
) {
}
