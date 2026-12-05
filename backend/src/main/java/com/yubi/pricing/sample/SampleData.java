package com.yubi.pricing.sample;

import com.yubi.pricing.daycount.BusinessDay;
import com.yubi.pricing.daycount.DayCount;
import com.yubi.pricing.model.CallScheduleEntry;
import com.yubi.pricing.model.TermSheet;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Built-in sample evaluation bond set. Inputs only - every price is computed at runtime. */
public final class SampleData {
    public static final String ENGINE_VER = "1.0.0";
    public static final int ELASTICITY_VERSION = 1;
    public static final int CURVE_SNAPSHOT_VERSION = 1;

    private static TermSheet ts(String id, int version, LocalDate issue, LocalDate maturity,
                                LocalDate firstCoupon, BigDecimal couponRate, int frequency,
                                DayCount dayCount, BusinessDay bd, String calendarId,
                                BigDecimal redemption, List<CallScheduleEntry> calls) {
        return new TermSheet(id, version, issue, maturity, firstCoupon, couponRate, frequency,
                dayCount, bd, calendarId, redemption, calls);
    }

    private static final List<CallScheduleEntry> NO_CALLS = List.of();

    public static final TermSheet UST_2Y_5_00 = ts(
            "UST-2Y-5.00", 1, LocalDate.of(2025, 6, 15), LocalDate.of(2027, 6, 15), null,
            new BigDecimal("0.0500"), 2, DayCount.ActActIcma, BusinessDay.Following, "WEEKENDS",
            new BigDecimal("100"), NO_CALLS);
    public static final TermSheet GILT_10Y_4_25 = ts(
            "GILT-10Y-4.25", 1, LocalDate.of(2024, 1, 31), LocalDate.of(2034, 1, 31), null,
            new BigDecimal("0.0425"), 2, DayCount.ActActIcma, BusinessDay.ModifiedFollowing, "WEEKENDS",
            new BigDecimal("100"), NO_CALLS);
    public static final TermSheet ZERO_5Y = ts(
            "ZERO-5Y", 1, LocalDate.of(2025, 1, 1), LocalDate.of(2030, 1, 1), null,
            new BigDecimal("0.0000"), 1, DayCount.Act365F, BusinessDay.Unadjusted, "WEEKENDS",
            new BigDecimal("100"), NO_CALLS);
    public static final TermSheet CORP_5Y_6_00 = ts(
            "CORP-5Y-6.00", 1, LocalDate.of(2025, 3, 31), LocalDate.of(2030, 3, 31), null,
            new BigDecimal("0.0600"), 4, DayCount.Thirty360US, BusinessDay.Following, "WEEKENDS",
            new BigDecimal("100"), NO_CALLS);

    public static List<TermSheet> all() {
        return List.of(UST_2Y_5_00, GILT_10Y_4_25, ZERO_5Y, CORP_5Y_6_00);
    }

    public static Map<String, BigDecimal> yields() {
        return Map.of(
                "UST-2Y-5.00", new BigDecimal("0.0450"),
                "GILT-10Y-4.25", new BigDecimal("0.0425"),
                "ZERO-5Y", new BigDecimal("0.0500"),
                "CORP-5Y-6.00", new BigDecimal("0.0600")
        );
    }

    public static java.util.Optional<TermSheet> find(String isin) {
        return all().stream().filter(t -> t.id().equals(isin)).findFirst();
    }

    private SampleData() {
    }
}
