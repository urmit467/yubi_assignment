package com.yubi.pricing.model;

import com.yubi.pricing.daycount.BusinessDay;
import com.yubi.pricing.daycount.DayCount;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Versioned term sheet. All fields are inputs; changing any field produces a new
 * version and therefore a new audit hash.
 */
public record TermSheet(
        String id,
        int version,
        LocalDate issueDate,
        LocalDate maturity,
        LocalDate firstCoupon, // optional first coupon date to model short/long first stubs
        BigDecimal couponRate, // annual, e.g. 0.0525
        int frequency, // payments per year (1, 2, 4, or 12)
        DayCount dayCount,
        BusinessDay bdConvention,
        String calendarId,
        BigDecimal redemption, // per 100 face
        List<CallScheduleEntry> callSchedule
) {
    public void validate() {
        if (frequency == 0 || 12 % frequency != 0) {
            throw new IllegalArgumentException("ZeroFrequency");
        }
        if (!maturity.isAfter(issueDate)) {
            throw new IllegalArgumentException("BadSchedule");
        }
    }
}
