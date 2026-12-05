package com.yubi.pricing.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A single call schedule entry (date -> call price per 100 face). */
public record CallScheduleEntry(LocalDate date, BigDecimal price) {
}
