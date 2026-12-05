package com.yubi.pricing.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A single cash flow on a bond schedule. */
public record CashFlow(
        LocalDate date,
        LocalDate accrualStart,
        LocalDate accrualEnd,
        BigDecimal amount // per 100 face, including redemption on the final coupon
) {
}
