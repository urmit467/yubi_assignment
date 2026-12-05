package com.yubi.pricing.controller;

import com.yubi.pricing.elasticity.ElasticityService;
import com.yubi.pricing.model.ElasticityModel;
import com.yubi.pricing.model.QuoteRequest;
import com.yubi.pricing.model.QuoteResponse;
import com.yubi.pricing.sample.SampleData;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** POST /v1/quote - Lerner markup elasticity-based client quote. */
@RestController
@RequestMapping("/v1/quote")
public class QuoteController {

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public QuoteResponse quote(@RequestBody QuoteRequest req) {
        var model = new ElasticityModel(SampleData.ELASTICITY_VERSION, req.epsilon());
        BigDecimal quote = ElasticityService.optimalQuote(req.fairValue(), model, req.minEdge());
        return new QuoteResponse(
                req.isin(), req.fairValue().toString(), quote.toString(), model);
    }
}
