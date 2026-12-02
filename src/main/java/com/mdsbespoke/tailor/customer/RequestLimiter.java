package com.mdsbespoke.tailor.customer;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts events per key inside a time window, e.g. "sign-in codes requested for this email".
 * In memory, which is right for one server; move to Redis or the database if the API is ever
 * run on several instances.
 */
final class RequestLimiter {

    private static final int MAX_ENTRIES = 20_000;

    private record Entry(int count, Instant windowStart) {
    }

    private final int limit;
    private final Duration window;
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    RequestLimiter(int limit, Duration window) {
        this.limit = limit;
        this.window = window;
    }

    /** Records one event and says whether it is still within the limit. */
    boolean tryAcquire(String key) {
        if (entries.size() > MAX_ENTRIES) {
            entries.entrySet().removeIf(e -> expired(e.getValue()));
            if (entries.size() > MAX_ENTRIES) {
                entries.clear();
            }
        }
        Instant now = Instant.now();
        Entry entry = entries.merge(key, new Entry(1, now), (old, ignored) ->
                expired(old) ? new Entry(1, now) : new Entry(old.count() + 1, old.windowStart()));
        return entry.count() <= limit;
    }

    private boolean expired(Entry entry) {
        return entry.windowStart().plus(window).isBefore(Instant.now());
    }
}
