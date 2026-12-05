package com.yubi.pricing.controller;

import com.yubi.pricing.model.TermSheet;
import com.yubi.pricing.service.TermSheetRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Dynamic term-sheet registry.
 *
 * POST /v1/term-sheet  - register (validate + store) an arbitrary term sheet so it can
 *   be priced by /v1/price without any prior registration.
 * GET  /v1/term-sheet/{isin} - retrieve a registered term sheet.
 *
 * Together with an inline termSheet body on /v1/price, this makes the engine work
 * against out-of-sample instruments instead of a hardcoded lookup table.
 */
@RestController
@RequestMapping("/v1/term-sheet")
public class TermSheetController {

    private final TermSheetRepository repo;

    public TermSheetController(TermSheetRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<TermSheet> list() {
        return repo.all();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TermSheet register(@RequestBody TermSheet ts) {
        return repo.save(ts);
    }

    @GetMapping("/{isin}")
    @ResponseStatus(HttpStatus.OK)
    public TermSheet get(@PathVariable String isin) {
        return repo.find(isin)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "unknown isin " + isin));
    }
}
