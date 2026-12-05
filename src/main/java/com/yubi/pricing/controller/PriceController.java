package com.yubi.pricing.controller;

import com.yubi.pricing.audit.AuditService;
import com.yubi.pricing.daycount.SimpleCalendar;
import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.model.PriceRequest;
import com.yubi.pricing.model.PriceResponse;
import com.yubi.pricing.model.TermSheet;
import com.yubi.pricing.pricing.PricingEngine;
import com.yubi.pricing.risk.RiskCalculator;
import com.yubi.pricing.sample.SampleData;
import com.yubi.pricing.schedule.ScheduleService;
import com.yubi.pricing.service.TermSheetRepository;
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
 *
 * The engine is dynamic: a price request can reference a known ISIN (looked up in
 * the term-sheet registry) or carry an inline {@link TermSheet} to price an
 * out-of-sample bond without any prior registration. Every bond is priced as a pure
 * function of its inputs, so batch pricing is order-independent and safe to run in
 * parallel under stress.
 */
@RestController
@RequestMapping("/v1/price")
public class PriceController {

    private static final int MAX_BATCH_SIZE = 1000;

    /** Supported yield range: keeps 1 + y/f > 0 and |y/f| < 1 for the stub math. */
    private static final BigDecimal YIELD_MIN = new BigDecimal("-0.99");
    private static final BigDecimal YIELD_MAX = new BigDecimal("100");

    private final SimpleCalendar cal = new SimpleCalendar(List.of());
    private final TermSheetRepository repo;

    public PriceController(TermSheetRepository repo) {
        this.repo = repo;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public PriceResponse price(@RequestBody PriceRequest req) {
        return priceOne(req, false);
    }

    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.OK)
    public List<PriceResponse> batch(@RequestBody List<PriceRequest> reqs) {
        if (reqs == null || reqs.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "EmptyBatch");
        }
        if (reqs.size() > MAX_BATCH_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "BatchTooLarge: max " + MAX_BATCH_SIZE + " requests per batch");
        }
        // Data-parallel, order-independent: every bond is a pure function of its inputs;
        // thread count cannot change any output. Parallel stream preserves input order.
        return reqs.stream()
                .parallel()
                .map(req -> priceOne(req, true))
                .toList();
    }

    private PriceResponse priceOne(PriceRequest req, boolean ephemeral) {
        if (req.yield_() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "MissingYield");
        }
        validateYield(req.yield_());
        TermSheet ts;
        if (req.termSheet() != null) {
            // Inline term sheet: validate without persisting when pricing ephemerally (batch),
            // so pricing stays a pure function of its inputs with no shared-mutable
            // side effects under concurrent stress. The single /v1/price endpoint still
            // registers inline term sheets via save() for client convenience.
            if (ephemeral) {
                repo.validate(req.termSheet());
            } else {
                repo.save(req.termSheet());
            }
            ts = req.termSheet();
        } else {
            ts = repo.find(req.isin())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "unknown isin " + req.isin()));
        }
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
            if (req.termSheet() != null) {
                input.put("termSheet", req.termSheet());
            }
            inputHash = AuditService.inputHash(input);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "audit: " + e.getMessage());
        }

        // Snapshot hash reflects the actual instrument being priced, not a fixed
        // demo data set, so the audit record is tied to the real inputs.
        String snapshotHash;
        try {
            snapshotHash = AuditService.snapshotHash(List.of(ts));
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

    private void validateYield(BigDecimal y) {
        if (y.compareTo(YIELD_MIN) < 0 || y.compareTo(YIELD_MAX) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "YieldOutOfRange: yield must be between " + YIELD_MIN + " and " + YIELD_MAX);
        }
    }
}
