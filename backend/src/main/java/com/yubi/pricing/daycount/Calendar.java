package com.yubi.pricing.daycount;

import java.time.LocalDate;

/** Immutable calendar used for schedule generation (deterministic across runs). */
public interface Calendar {
    LocalDate adjust(LocalDate d, BusinessDay conv);
    boolean isBusinessDay(LocalDate d);
}
