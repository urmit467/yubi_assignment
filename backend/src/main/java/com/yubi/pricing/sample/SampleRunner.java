package com.yubi.pricing.sample;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yubi.pricing.audit.AuditService;
import com.yubi.pricing.daycount.SimpleCalendar;
import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.model.PriceResponse;
import com.yubi.pricing.pricing.PricingEngine;
import com.yubi.pricing.risk.RiskCalculator;
import com.yubi.pricing.schedule.ScheduleService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Prices the built-in sample evaluation bond set and prints JSON lines (mirrors `cargo run --sample`). */
public final class SampleRunner {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final SimpleCalendar CAL = new SimpleCalendar(List.of());

    private SampleRunner() {
    }

    public static void runSample() {
        for (var ts : SampleData.all()) {
            BigDecimal y = SampleData.yields().get(ts.id());
            LocalDate settle = ts.issueDate();
            try {
                PriceResponse resp = price(ts.id(), ts, settle, y);
                System.out.println(MAPPER.writeValueAsString(resp));
            } catch (Exception e) {
                System.err.println("failed to price " + ts.id() + ": " + e.getMessage());
            }
        }
    }

    static PriceResponse price(String isin, com.yubi.pricing.model.TermSheet ts, LocalDate settle, java.math.BigDecimal y) throws Exception {
        List<CashFlow> flows = ScheduleService.buildSchedule(ts, CAL);
        java.math.BigDecimal dirty = PricingEngine.dirtyPrice(flows, settle, y, ts.frequency());
        java.math.BigDecimal acc = PricingEngine.accrued(flows, settle, ts);
        java.math.BigDecimal clean = dirty.subtract(acc);
        com.yubi.pricing.model.Risk r = RiskCalculator.risk(flows, settle, y, ts.frequency());

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("isin", isin);
        input.put("settle", settle);
        input.put("yield", y);
        String inputHash = AuditService.inputHash(input);
        String snapshotHash;
        try {
            snapshotHash = AuditService.snapshotHash(SampleData.all());
        } catch (Exception e) {
            snapshotHash = "sha256:unset";
        }

        com.yubi.pricing.model.AuditRecord audit = new com.yubi.pricing.model.AuditRecord(
                SampleData.ENGINE_VER, ts.version(), snapshotHash, SampleData.ELASTICITY_VERSION,
                inputHash, settle.toString());

        return new com.yubi.pricing.model.PriceResponse(
                isin,
                clean.toString(), dirty.toString(), acc.toString(), y,
                r.modDuration().toString(), r.convexity().toString(), r.dv01().toString(), audit);
    }
}
