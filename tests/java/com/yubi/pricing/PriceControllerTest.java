package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Controller-level integration tests for {@code /v1/price*, /v1/quote, /v1/schedule}.
 *
 * Verifies the API is dynamic (out-of-sample inline term sheets), rejects adversarial
 * inputs (unknown ISIN, extreme yield, oversized batch), returns deterministic audit
 * hashes for identical inputs, and keeps HTTP-layer behavior stable.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PriceControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private String priceBody(String isin, String settle, String yieldValue) throws Exception {
        return mapper.writeValueAsString(Map.of("isin", isin, "settle", settle, "yield", yieldValue));
    }

    private Map<String, Object> postPrice(String body) throws Exception {
        String content = mvc.perform(post("/v1/price")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        @SuppressWarnings("unchecked")
        Map<String, Object> parsed = mapper.readValue(content, Map.class);
        return parsed;
    }

    @Test
    void priceKnownIsinReturns200WithAllFields() throws Exception {
        mvc.perform(post("/v1/price")
                .contentType(MediaType.APPLICATION_JSON)
                .content(priceBody("UST-2Y-5.00", "2025-06-15", "0.0450")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isin").value("UST-2Y-5.00"))
                .andExpect(jsonPath("$.clean_price").exists())
                .andExpect(jsonPath("$.dirty_price").exists())
                .andExpect(jsonPath("$.accrued").exists())
                .andExpect(jsonPath("$.yield").exists())
                .andExpect(jsonPath("$.mod_duration").exists())
                .andExpect(jsonPath("$.convexity").exists())
                .andExpect(jsonPath("$.dv01").exists())
                .andExpect(jsonPath("$.audit.engine_ver").value("1.0.0"))
                .andExpect(jsonPath("$.audit.input_hash").exists())
                .andExpect(jsonPath("$.audit.snapshot_hash").exists());
    }

    @Test
    void priceUnknownIsinReturns404() throws Exception {
        mvc.perform(post("/v1/price")
                .contentType(MediaType.APPLICATION_JSON)
                .content(priceBody("DOES-NOT-EXIST", "2025-06-15", "0.05")))
                .andExpect(status().isNotFound());
    }

    @Test
    void priceExtremeYieldReturns400() throws Exception {
        mvc.perform(post("/v1/price")
                .contentType(MediaType.APPLICATION_JSON)
                .content(priceBody("UST-2Y-5.00", "2025-06-15", "-2.0")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void priceInlineTermSheetWorksWithoutPriorRegistration() throws Exception {
        String tsJson = """
            {"id":"AD-HOC-1Y","version":1,"issue_date":"2025-01-01","maturity":"2026-01-01",
             "coupon_rate":0.05,"frequency":1,"day_count":"Act365F","bd_convention":"Unadjusted",
             "calendar_id":"WEEKENDS","redemption":100,"call_schedule":[]}""";
        mvc.perform(post("/v1/price")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"isin\":\"AD-HOC-1Y\",\"settle\":\"2025-01-01\",\"yield\":0.05,\"term_sheet\":" + tsJson + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isin").value("AD-HOC-1Y"))
                .andExpect(jsonPath("$.audit.input_hash").exists());
    }

    @Test
    void batchOverLimitReturns413() throws Exception {
        List<Map<String, String>> reqs = IntStream.range(0, 1001)
                .mapToObj(i -> Map.of("isin", "UST-2Y-5.00", "settle", "2025-06-15", "yield", "0.05"))
                .collect(Collectors.toList());
        mvc.perform(post("/v1/price/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(reqs)))
                .andExpect(status().is(HttpStatus.PAYLOAD_TOO_LARGE.value()));
    }

    @Test
    void batchNormalReturnsListPreservingOrder() throws Exception {
        mvc.perform(post("/v1/price/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(List.of(
                        Map.of("isin", "UST-2Y-5.00", "settle", "2025-06-15", "yield", "0.0450"),
                        Map.of("isin", "GILT-10Y-4.25", "settle", "2024-01-31", "yield", "0.0425")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].isin").value("UST-2Y-5.00"))
                .andExpect(jsonPath("$[1].isin").value("GILT-10Y-4.25"));
    }

    @Test
    void identicalPriceRequestsGiveIdenticalInputHash() throws Exception {
        String body = priceBody("CORP-5Y-6.00", "2025-03-31", "0.06");
        Map<String, Object> p1 = postPrice(body);
        Map<String, Object> p2 = postPrice(body);
        @SuppressWarnings("unchecked")
        Map<String, Object> a1 = (Map<String, Object>) p1.get("audit");
        @SuppressWarnings("unchecked")
        Map<String, Object> a2 = (Map<String, Object>) p2.get("audit");
        assertEquals(a1.get("input_hash"), a2.get("input_hash"));
        assertEquals(a1.get("snapshot_hash"), a2.get("snapshot_hash"));
    }

    @Test
    void quoteEndpointReturns200() throws Exception {
        mvc.perform(post("/v1/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of(
                        "isin", "Q1", "fair_value", 100.0, "epsilon", -2.0, "min_edge", 0.05))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isin").value("Q1"))
                .andExpect(jsonPath("$.quote").exists());
    }

    @Test
    void scheduleEndpointReturns200() throws Exception {
        mvc.perform(get("/v1/schedule/UST-2Y-5.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(4));
    }
}
