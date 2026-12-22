package com.mdsbespoke.tailor.auth;

import java.time.Duration;
import java.time.Instant;

/**
 * How long a sign-in lasts. A session ends when it has not been used for {@code idle}, and in any case
 * {@code max} after it began, whichever comes first. Staff: a working day away and they are still in, a week and
 * they sign in again. Customers: a month away, three months at most. Plain Java, so it is easy to test.
 */
public record SessionPolicy(Duration staffIdle, Duration staffMax, Duration customerIdle, Duration customerMax) {

    public static final SessionPolicy DEFAULT =
            new SessionPolicy(Duration.ofHours(24), Duration.ofDays(7), Duration.ofDays(30), Duration.ofDays(90));

    /** How often "last seen" is written at most: once a minute is plenty to measure idle time in hours. */
    static final Duration TOUCH_EVERY = Duration.ofMinutes(1);

    public SessionPolicy {
        if (staffIdle.compareTo(Duration.ofMinutes(5)) < 0 || customerIdle.compareTo(Duration.ofMinutes(5)) < 0
                || staffMax.compareTo(staffIdle) < 0 || customerMax.compareTo(customerIdle) < 0) {
            throw new IllegalArgumentException("Session lifetimes: idle must be at least 5 minutes and no longer than the maximum.");
        }
    }

    public Duration idle(SessionKind kind) {
        return kind == SessionKind.STAFF ? staffIdle : customerIdle;
    }

    public Duration max(SessionKind kind) {
        return kind == SessionKind.STAFF ? staffMax : customerMax;
    }

    public boolean alive(SessionKind kind, Instant createdAt, Instant lastSeenAt, Instant now) {
        return now.isBefore(lastSeenAt.plus(idle(kind))) && now.isBefore(createdAt.plus(max(kind)));
    }

    static boolean shouldTouch(Instant lastSeenAt, Instant now) {
        return !now.isBefore(lastSeenAt.plus(TOUCH_EVERY));
    }
}
