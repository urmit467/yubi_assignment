package com.yubi.pricing.daycount;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.TreeSet;

/** Weekend-plus-holiday calendar backed by a {@link TreeSet} for deterministic iteration. */
public class SimpleCalendar implements Calendar {
    private final TreeSet<LocalDate> holidays;

    public SimpleCalendar(Iterable<LocalDate> holidays) {
        this.holidays = new TreeSet<>();
        holidays.forEach(this.holidays::add);
    }

    @Override
    public LocalDate adjust(LocalDate d, BusinessDay conv) {
        return switch (conv) {
            case Unadjusted -> d;
            case Following -> rollForward(d);
            case Preceding -> rollBackward(d);
            case ModifiedFollowing -> {
                LocalDate rolled = rollForward(d);
                yield rolled.getMonth() != d.getMonth() ? rollBackward(d) : rolled;
            }
        };
    }

    @Override
    public boolean isBusinessDay(LocalDate d) {
        return d.getDayOfWeek() != DayOfWeek.SATURDAY
                && d.getDayOfWeek() != DayOfWeek.SUNDAY
                && !holidays.contains(d);
    }

    private LocalDate rollForward(LocalDate d) {
        while (!isBusinessDay(d)) {
            d = d.plusDays(1);
        }
        return d;
    }

    private LocalDate rollBackward(LocalDate d) {
        while (!isBusinessDay(d)) {
            d = d.minusDays(1);
        }
        return d;
    }
}
