package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.yubi.pricing.daycount.BusinessDay;
import com.yubi.pricing.daycount.DayCount;
import com.yubi.pricing.daycount.DayCountFraction;
import com.yubi.pricing.daycount.SimpleCalendar;
import com.yubi.pricing.elasticity.ElasticityService;
import com.yubi.pricing.model.AuditRecord;
import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.model.ElasticityModel;
import com.yubi.pricing.model.TermSheet;
import com.yubi.pricing.pricing.PricingEngine;
import com.yubi.pricing.risk.RiskCalculator;
import com.yubi.pricing.schedule.ScheduleService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PricingTest {

    private static final SimpleCalendar CAL = new SimpleCalendar(List.of());

    private TermSheet mkTs(String id, LocalDate issue, LocalDate maturity, BigDecimal rate,
            int freq, DayCount dc) {
        return new TermSheet(id, 1, issue, maturity, null, rate, freq, dc,
                BusinessDay.Unadjusted, "WEEKENDS", BigDecimal.valueOf(100), List.of());
    }

    private List<CashFlow> flows(TermSheet ts) {
        return ScheduleService.buildSchedule(ts, CAL);
    }

    @Test
    void parBondPricesAt100AtCouponYield() {
        TermSheet ts = mkTs("PAR", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        LocalDate settle = LocalDate.of(2025, 6, 1);
        BigDecimal dirty = PricingEngine.dirtyPrice(fs, settle, BigDecimal.valueOf(0.05), 1);
        BigDecimal acc = PricingEngine.accrued(fs, settle, ts);
        BigDecimal clean = dirty.subtract(acc);
        assertTrue(clean.subtract(BigDecimal.valueOf(100)).abs().compareTo(BigDecimal.valueOf(0.001)) < 0,
                "clean=" + clean + " dirty=" + dirty + " acc=" + acc);
    }

    @Test
    void priceStrictlyDecreasingInYield() {
        TermSheet ts = mkTs("X", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        LocalDate settle = LocalDate.of(2025, 9, 1);
        BigDecimal pl = PricingEngine.dirtyPrice(fs, settle, BigDecimal.valueOf(0.04), 1);
        BigDecimal pm = PricingEngine.dirtyPrice(fs, settle, BigDecimal.valueOf(0.05), 1);
        BigDecimal ph = PricingEngine.dirtyPrice(fs, settle, BigDecimal.valueOf(0.06), 1);
        assertTrue(pl.compareTo(pm) > 0 && pm.compareTo(ph) > 0);
    }

    @Test
    void cleanPlusAccruedEqualsDirty() {
        TermSheet ts = mkTs("X", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        LocalDate settle = LocalDate.of(2025, 9, 1);
        BigDecimal y = BigDecimal.valueOf(0.05);
        BigDecimal dirty = PricingEngine.dirtyPrice(fs, settle, y, 1);
        BigDecimal clean = PricingEngine.cleanPrice(fs, settle, y, 1, ts);
        BigDecimal acc = PricingEngine.accrued(fs, settle, ts);
        assertTrue(clean.add(acc).subtract(dirty).abs().compareTo(BigDecimal.valueOf(0.000000001)) < 0);
    }

    @Test
    void accruedZeroOnCouponDateAndGrowsWithinPeriod() {
        TermSheet ts = mkTs("X", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        BigDecimal aOn = PricingEngine.accrued(fs, LocalDate.of(2025, 6, 1), ts);
        BigDecimal aLater = PricingEngine.accrued(fs, LocalDate.of(2025, 7, 1), ts);
        assertTrue(aOn.abs().compareTo(BigDecimal.valueOf(0.000000001)) < 0, "accrued on coupon date=" + aOn);
        assertTrue(aLater.compareTo(aOn) > 0, "accrued must grow within a period");
    }

    @Test
    void yieldSolverRoundTripIsStable() {
        TermSheet ts = mkTs("X", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        LocalDate settle = LocalDate.of(2025, 9, 1);
        BigDecimal dirty = PricingEngine.dirtyPrice(fs, settle, BigDecimal.valueOf(0.057), 1);
        BigDecimal y = PricingEngine.solveYield(fs, settle, dirty, 1);
        BigDecimal back = PricingEngine.dirtyPrice(fs, settle, y, 1);
        assertTrue(y.subtract(BigDecimal.valueOf(0.057)).abs().compareTo(BigDecimal.valueOf(0.0001)) < 0);
        assertTrue(back.subtract(dirty).abs().compareTo(BigDecimal.valueOf(0.0001)) < 0);
    }

    @Test
    void dv01AndConvexitySignsForOptionFreeBond() {
        TermSheet ts = mkTs("X", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        LocalDate settle = LocalDate.of(2025, 9, 1);
        com.yubi.pricing.model.Risk r = RiskCalculator.risk(fs, settle, BigDecimal.valueOf(0.05), 1);
        assertTrue(r.modDuration().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(r.convexity().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(r.dv01().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void scheduleMonotonicWithRedemptionOnLastCoupon() {
        TermSheet ts = mkTs("X", LocalDate.of(2020, 1, 1), LocalDate.of(2025, 1, 1),
                BigDecimal.valueOf(0.04), 2, DayCount.Thirty360E);
        List<CashFlow> fs = flows(ts);
        assertEquals(10, fs.size());
        for (int i = 1; i < fs.size(); i++) {
            assertTrue(fs.get(i).date().isAfter(fs.get(i - 1).date()));
        }
        assertTrue(fs.get(fs.size() - 1).amount().compareTo(BigDecimal.valueOf(100)) > 0);
    }

    @Test
    void zeroCouponBondEqualsDiscountedRedemption() {
        TermSheet ts = mkTs("ZC", LocalDate.of(2025, 6, 1), LocalDate.of(2030, 6, 1),
                BigDecimal.ZERO, 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        LocalDate settle = LocalDate.of(2025, 6, 1);
        BigDecimal pAt0 = PricingEngine.dirtyPrice(fs, settle, BigDecimal.ZERO, 1);
        assertTrue(pAt0.subtract(BigDecimal.valueOf(100)).abs().compareTo(BigDecimal.valueOf(0.000000001)) < 0);
        BigDecimal pAt05 = PricingEngine.dirtyPrice(fs, settle, BigDecimal.valueOf(0.05), 1);
        assertTrue(pAt05.compareTo(BigDecimal.ZERO) > 0 && pAt05.compareTo(BigDecimal.valueOf(100)) < 0);
    }

    @Test
    void negativeYieldStillProducesFinitePositivePrice() {
        TermSheet ts = mkTs("Z", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        LocalDate settle = LocalDate.of(2025, 6, 1);
        BigDecimal p = PricingEngine.dirtyPrice(fs, settle, new BigDecimal("-0.02"), 1);
        assertTrue(p.compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void actActIcmaAcrossLeapDayFeb29() {
        TermSheet ts = mkTs("L", LocalDate.of(2028, 2, 28), LocalDate.of(2028, 8, 28),
                BigDecimal.valueOf(0.04), 2, DayCount.ActActIcma);
        List<CashFlow> fs = flows(ts);
        assertTrue(!fs.isEmpty());
        BigDecimal yf = DayCountFraction.yearFraction(DayCount.ActActIcma,
                LocalDate.of(2028, 2, 28), LocalDate.of(2028, 2, 29),
                LocalDate.of(2028, 8, 28), 2);
        assertTrue(yf.compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void monthEnd30360UsDiffersFrom30360E() {
        LocalDate d1 = LocalDate.of(2026, 1, 31);
        LocalDate d2 = LocalDate.of(2026, 2, 28);
        BigDecimal us = DayCountFraction.yearFraction(DayCount.Thirty360US, d1, d2, null, 2);
        BigDecimal eu = DayCountFraction.yearFraction(DayCount.Thirty360E, d1, d2, null, 2);
        assertEquals(false, us.equals(eu));
    }

    @Test
    void elasticityElasticMarksUpOverFairValue() {
        ElasticityModel model = new ElasticityModel(1, new BigDecimal("-2.0"));
        BigDecimal q = ElasticityService.optimalQuote(BigDecimal.valueOf(100), model, BigDecimal.valueOf(0.05));
        assertTrue(q.subtract(BigDecimal.valueOf(200)).abs().compareTo(BigDecimal.valueOf(0.001)) < 0,
                "quote=" + q);
    }

    @Test
    void elasticityInelasticFloorsAtMinEdge() {
        ElasticityModel model = new ElasticityModel(1, new BigDecimal("-0.5"));
        BigDecimal q = ElasticityService.optimalQuote(BigDecimal.valueOf(100), model, BigDecimal.valueOf(0.10));
        assertTrue(q.subtract(BigDecimal.valueOf(100.10)).abs().compareTo(BigDecimal.valueOf(0.001)) < 0,
                "quote=" + q);
    }

    @Test
    void identicalInputsGiveIdenticalAuditHash() throws Exception {
        Map<String, Object> a = Map.of("isin", "X", "settle", "2025-09-01", "yield", new BigDecimal("0.05"));
        Map<String, Object> b = Map.of("isin", "X", "settle", "2025-09-01", "yield", new BigDecimal("0.05"));
        assertEquals(com.yubi.pricing.audit.AuditService.inputHash(a),
                com.yubi.pricing.audit.AuditService.inputHash(b));
    }

    @Test
    void anyInputChangeChangesTheAuditHash() throws Exception {
        Map<String, Object> h1 = Map.of("isin", "X", "yield", new BigDecimal("0.05"));
        Map<String, Object> h2 = Map.of("isin", "X", "yield", new BigDecimal("0.051"));
        Map<String, Object> h3 = Map.of("isin", "Y", "yield", new BigDecimal("0.05"));
        assertEquals(false, com.yubi.pricing.audit.AuditService.inputHash(h1)
                .equals(com.yubi.pricing.audit.AuditService.inputHash(h2)));
        assertEquals(false, com.yubi.pricing.audit.AuditService.inputHash(h1)
                .equals(com.yubi.pricing.audit.AuditService.inputHash(h3)));
    }

    @Test
    void settleAfterMaturityErrors() {
        TermSheet ts = mkTs("X", LocalDate.of(2025, 6, 1), LocalDate.of(2026, 6, 1),
                BigDecimal.valueOf(0.05), 1, DayCount.Act365F);
        List<CashFlow> fs = flows(ts);
        assertThrows(IllegalArgumentException.class,
                () -> PricingEngine.accrued(fs, LocalDate.of(2027, 1, 1), ts));
    }

    @Test
    void auditRecordHasExpectedFields() {
        AuditRecord rec = new AuditRecord("1.0.0", 1, "abc", 1, "hash", "2025-06-01");
        assertEquals("1.0.0", rec.engineVer());
        assertEquals(1, rec.termSheetVer());
        assertEquals("abc", rec.snapshotHash());
        assertEquals(1, rec.elasticityVer());
        assertEquals("hash", rec.inputHash());
        assertEquals("2025-06-01", rec.settledOn());
        assertDoesNotThrow(rec::toString);
    }
}
