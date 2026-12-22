package com.mdsbespoke.tailor.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SessionPolicyTest {

    private static final Instant START = Instant.parse("2026-12-21T09:00:00Z");
    private final SessionPolicy policy = SessionPolicy.DEFAULT;

    @Test
    void staffStaySignedInThroughAWorkingDayAndOvernight() {
        assertTrue(policy.alive(SessionKind.STAFF, START, START, START.plus(Duration.ofHours(8))));
        assertTrue(policy.alive(SessionKind.STAFF, START, START, START.plus(Duration.ofHours(23))));
        assertFalse(policy.alive(SessionKind.STAFF, START, START, START.plus(Duration.ofHours(24))));
    }

    @Test
    void usingItKeepsItAliveButNotPastTheMaximum() {
        Instant sixDays = START.plus(Duration.ofDays(6));
        assertTrue(policy.alive(SessionKind.STAFF, START, sixDays, sixDays.plus(Duration.ofHours(1))));
        Instant lastMinute = START.plus(Duration.ofDays(7)).minusSeconds(60);
        assertFalse(policy.alive(SessionKind.STAFF, START, lastMinute, START.plus(Duration.ofDays(7))));
    }

    @Test
    void customersStayForAMonthAwayAndThreeMonthsAtMost() {
        assertTrue(policy.alive(SessionKind.CUSTOMER, START, START, START.plus(Duration.ofDays(29))));
        assertFalse(policy.alive(SessionKind.CUSTOMER, START, START, START.plus(Duration.ofDays(30))));
        Instant day89 = START.plus(Duration.ofDays(89));
        assertTrue(policy.alive(SessionKind.CUSTOMER, START, day89, day89.plus(Duration.ofHours(1))));
        assertFalse(policy.alive(SessionKind.CUSTOMER, START, day89, START.plus(Duration.ofDays(90))));
    }

    @Test
    void lastSeenIsWrittenAtMostOnceAMinute() {
        assertFalse(SessionPolicy.shouldTouch(START, START.plusSeconds(59)));
        assertTrue(SessionPolicy.shouldTouch(START, START.plusSeconds(60)));
    }

    @Test
    void lifetimesThatMakeNoSenseAreRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> new SessionPolicy(Duration.ofMinutes(1), Duration.ofDays(7), Duration.ofDays(30), Duration.ofDays(90)));
        assertThrows(IllegalArgumentException.class,
                () -> new SessionPolicy(Duration.ofDays(8), Duration.ofDays(7), Duration.ofDays(30), Duration.ofDays(90)));
        assertEquals(Duration.ofDays(90), policy.max(SessionKind.CUSTOMER));
    }
}
