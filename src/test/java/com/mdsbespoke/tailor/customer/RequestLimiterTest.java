package com.mdsbespoke.tailor.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class RequestLimiterTest {

    @Test
    void allowsUpToTheLimitThenRefusesPerKey() {
        RequestLimiter limiter = new RequestLimiter(3, Duration.ofMinutes(15));
        assertTrue(limiter.tryAcquire("a@example.com"));
        assertTrue(limiter.tryAcquire("a@example.com"));
        assertTrue(limiter.tryAcquire("a@example.com"));
        assertFalse(limiter.tryAcquire("a@example.com"));
        // Another key has its own allowance.
        assertTrue(limiter.tryAcquire("b@example.com"));
    }

    @Test
    void startsAgainOnceTheWindowHasPassed() throws InterruptedException {
        RequestLimiter limiter = new RequestLimiter(1, Duration.ofMillis(30));
        assertTrue(limiter.tryAcquire("k"));
        assertFalse(limiter.tryAcquire("k"));
        Thread.sleep(60);
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    void emailsAreNormalisedToOneAccount() {
        assertEquals("anna@example.com", CustomerAuthService.normalise("  Anna@Example.COM "));
    }
}
