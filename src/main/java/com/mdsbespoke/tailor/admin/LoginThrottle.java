package com.mdsbespoke.tailor.admin;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Slows down password guessing: after {@value #MAX_FAILURES} wrong attempts within the window, the
 * address and the account are both locked for a while. In memory, which is right for one server;
 * move to Redis or the database if the API is ever run on several instances.
 */
@Component
public class LoginThrottle {

    static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_ENTRIES = 10_000;

    private record Entry(int failures, Instant windowStart) {
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    public boolean isLocked(String ip, String email) {
        return isLocked("ip:" + ip) || isLocked("acct:" + email.toLowerCase());
    }

    public void recordFailure(String ip, String email) {
        trim();
        bump("ip:" + ip);
        bump("acct:" + email.toLowerCase());
    }

    public void recordSuccess(String ip, String email) {
        entries.remove("ip:" + ip);
        entries.remove("acct:" + email.toLowerCase());
    }

    private boolean isLocked(String key) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return false;
        }
        if (expired(entry)) {
            entries.remove(key);
            return false;
        }
        return entry.failures() >= MAX_FAILURES;
    }

    private void bump(String key) {
        Instant now = Instant.now();
        entries.merge(key, new Entry(1, now), (old, ignored) ->
                expired(old) ? new Entry(1, now) : new Entry(old.failures() + 1, old.windowStart()));
    }

    private static boolean expired(Entry entry) {
        return entry.windowStart().plus(WINDOW).isBefore(Instant.now());
    }

    /** Keeps memory bounded if someone floods the endpoint with made-up addresses or emails. */
    private void trim() {
        if (entries.size() > MAX_ENTRIES) {
            entries.entrySet().removeIf(e -> expired(e.getValue()));
            if (entries.size() > MAX_ENTRIES) {
                entries.clear();
            }
        }
    }
}
