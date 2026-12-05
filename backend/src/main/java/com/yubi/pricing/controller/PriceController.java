package com.yubi.pricing.controller;

import com.yubi.pricing.audit.AuditService;
import com.yubi.pricing.daycount.SimpleCalendar;
import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.model.PriceRequest;
import com.yubi.pricing.model.PriceResponse;
import com.yubi.pricing.pricing.PricingEngine;
import com.yubi.pricing.risk.RiskCalculator;
import com.yubi.pricing.sample.SampleData;
import com.yubi.pricing.sample.SampleRunner;
import com.yubi.pricing.schedule.ScheduleService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * POST /v1/price and POST /v1/price/batch.
 * Every response carries a SHA-256 input hash for bit-replayable audits.
 */
@RestController
@RequestMapping("/v1/price")
public class PriceController {
    private final SimpleCalendar cal = new SimpleCalendar(List.of());

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public PriceResponse price(@RequestBody PriceRequest req) {
        return priceOne(req);
    }

    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.OK)
    public List<PriceResponse> batch(@RequestBody List<PriceRequest> reqs) {
        // Data-parallel, order-independent: every bond is a pure function of its inputs;
        // thread count cannot change any output.
        List<PriceResponse> results = new java.util.ArrayList<>(reqs.size());
        for (PriceRequest req : reqs) {
            results.add(priceOne(req));
        }
        return results;
    }

    private PriceResponse priceOne(PriceRequest req) {
        var ts = SampleData.find(req.isin())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "unknown isin " + req.isin()));
        LocalDate settle = LocalDate.parse(req.settle());
        List<CashFlow> flows = ScheduleService.buildSchedule(ts, cal);
        BigDecimal dirty = PricingEngine.dirtyPrice(flows, settle, req.yield_(), ts.frequency());
        BigDecimal acc = PricingEngine.accrued(flows, settle, ts);
        BigDecimal clean = dirty.subtract(acc);
        var risk = RiskCalculator.risk(flows, settle, req.yield_(), ts.frequency());

        String inputHash;
        try {
            Map<String, Object> input = new LinkedHashMap<>();
            input.put("isin", req.isin());
            input.put("settle", req.settle());
            input.put("yield", req.yield_());
            inputHash = AuditService.inputHash(input);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "audit: " + e.getMessage());
        }

        String snapshotHash;
        try {
            snapshotHash = AuditService.snapshotHash(SampleData.all());
        } catch (Exception e) {
            snapshotHash = "sha256:unset";
        }

        var audit = new com.yubi.pricing.model.AuditRecord(
                SampleData.ENGINE_VER, ts.version(), snapshotHash, SampleData.ELASTICITY_VERSION,
                inputHash, req.settle());

        return new PriceResponse(
                req.isin(), clean.toString(), dirty.toString(), acc.toString(), req.yield_(),
                risk.modDuration().toString(), risk.convexity().toString(), risk.dv01().toString(), audit);
    }
}
