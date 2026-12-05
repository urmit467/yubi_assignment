package com.yubi.pricing.controller;

import com.yubi.pricing.daycount.SimpleCalendar;
import com.yubi.pricing.model.CashFlow;
import com.yubi.pricing.sample.SampleData;
import com.yubi.pricing.schedule.ScheduleService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** GET /v1/schedule/{isin} - emit the cash-flow schedule for an instrument. */
@RestController
@RequestMapping("/v1/schedule")
public class ScheduleController {
    private final SimpleCalendar cal = new SimpleCalendar(List.of());

    @GetMapping("/{isin}")
    @ResponseStatus(HttpStatus.OK)
    public List<CashFlow> schedule(@PathVariable String isin) {
        var ts = SampleData.find(isin)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "unknown isin " + isin));
        return ScheduleService.buildSchedule(ts, cal);
    }
}
