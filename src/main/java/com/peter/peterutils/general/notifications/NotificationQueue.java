package com.peter.peterutils.general.notifications;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.LongSupplier;

/** Latest toggle per module, bounded and timed with a monotonic clock. */
public final class NotificationQueue {
    static final long DURATION = 2_000_000_000L;
    private static final int LIMIT = 3;

    public record Entry(String module, boolean enabled, long shownAt) { }

    private final LinkedHashMap<String, Entry> entries = new LinkedHashMap<>();
    private final LongSupplier clock;

    public NotificationQueue(LongSupplier clock) {
        this.clock = clock;
    }

    public void toggle(String module, boolean enabled) {
        if (module == null || module.isBlank()) return;
        prune();
        entries.remove(module);
        entries.put(module, new Entry(module, enabled, clock.getAsLong()));
        while (entries.size() > LIMIT) entries.pollFirstEntry();
    }

    public List<Entry> visible() {
        prune();
        return List.copyOf(entries.values());
    }

    public void clear() {
        entries.clear();
    }

    private void prune() {
        long now = clock.getAsLong();
        entries.values().removeIf(entry -> now - entry.shownAt() >= DURATION);
    }
}
