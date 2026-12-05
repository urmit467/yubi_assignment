package com.yubi.pricing.service;

import com.yubi.pricing.model.CallScheduleEntry;
import com.yubi.pricing.model.TermSheet;
import com.yubi.pricing.sample.SampleData;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * In-memory registry of versioned term sheets. Seeded with the built-in sample
 * evaluation set; new term sheets can be registered at runtime via {@link #save},
 * which makes the engine dynamic (able to price out-of-sample bonds) instead of a
 * hardcoded lookup table. {@link TermSheet} records are immutable, so the shared map
 * is safe for concurrent readers with no locking in the pricing path.
 */
@Component
public class TermSheetRepository {
    private final Map<String, TermSheet> store = new ConcurrentHashMap<>();

    public TermSheetRepository() {
        for (var ts : SampleData.all()) {
            store.put(ts.id(), ts);
        }
    }

    public Optional<TermSheet> find(String isin) {
        return Optional.ofNullable(store.get(isin));
    }

    public TermSheet save(TermSheet ts) {
        validate(ts);
        return store.put(ts.id(), ts);
    }

    /** Validate an arbitrary term sheet without persisting it (used for ephemeral pricing). */
    public void validate(TermSheet ts) {
        ts.validate();
        for (var entry : ts.callSchedule()) {
            if (entry.date().isBefore(ts.issueDate()) || entry.date().isAfter(ts.maturity())) {
                throw new IllegalArgumentException("CallOutsideTerm");
            }
            if (entry.price().signum() <= 0) {
                throw new IllegalArgumentException("NonPositiveCallPrice");
            }
        }
    }

    public List<TermSheet> all() {
        return List.copyOf(store.values());
    }
}
