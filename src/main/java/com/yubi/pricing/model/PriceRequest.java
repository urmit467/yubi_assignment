package com.yubi.pricing.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/** Request to price a single instrument.
 *
 * Supply either a known {@code isin} (looked up in the term-sheet registry) or an
 * inline {@code termSheet} to price an out-of-sample bond without a prior registration.
 */
public record PriceRequest(
        String isin,
        String settle,
        @JsonProperty("yield") BigDecimal yield_,
        TermSheet termSheet
) {
}
