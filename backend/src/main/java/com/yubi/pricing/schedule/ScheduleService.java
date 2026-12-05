package com.yubi.pricing.schedule;

import com.yubi.pricing.daycount.BusinessDay;
import com.yubi.pricing.daycount.Calendar;
import com.yubi.pricing.daycount.DayCountFraction;
import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.model.TermSheet;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builds the cash-flow schedule backward from maturity with calendar adjustment
 * and stub handling. Returns flows sorted by ascending date; the final coupon
 * carries redemption.
 */
public final class ScheduleService {
    private static final MathContext MC = MathContext.DECIMAL128;

    private ScheduleService() {
    }

    public static List<CashFlow> buildSchedule(TermSheet ts, Calendar cal) {
        ts.validate();
        int stepMonths = 12 / ts.frequency();

        List<LocalDate> unadjusted = new ArrayList<>();
        unadjusted.add(ts.maturity());
        LocalDate cursor = ts.maturity();
        while (true) {
            LocalDate prev = cursor.minusMonths(stepMonths);
            if (prev == null || !prev.isAfter(ts.issueDate())) {
                break;
            }
            unadjusted.add(prev);
            cursor = prev;
        }
        unadjusted.add(ts.issueDate());
        Collections.reverse(unadjusted);

        if (unadjusted.size() < 2) {
            throw new IllegalArgumentException("BadSchedule");
        }

        List<CashFlow> flows = new ArrayList<>(unadjusted.size() - 1);
        int n = unadjusted.size();
        for (int i = 0; i < n - 1; i++) {
            LocalDate start = unadjusted.get(i);
            LocalDate end = unadjusted.get(i + 1);
            LocalDate payDate = cal.adjust(end, ts.bdConvention());
            BigDecimal yf = DayCountFraction.yearFraction(ts.dayCount(), start, end, end, ts.frequency());
            BigDecimal amount = ts.couponRate().multiply(yf, MC).multiply(BigDecimal.valueOf(100), MC);
            if (i == n - 2) {
                amount = amount.add(ts.redemption(), MC);
            }
            flows.add(new CashFlow(payDate, start, end, amount));
        }
        return flows;
    }
}
