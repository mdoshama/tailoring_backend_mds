package com.mdsbespoke.tailor.admin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LoginThrottleTest {

    @Test
    void locksAfterRepeatedFailuresAndClearsOnSuccess() {
        LoginThrottle throttle = new LoginThrottle();
        for (int i = 0; i < LoginThrottle.MAX_FAILURES - 1; i++) {
            throttle.recordFailure("1.2.3.4", "Admin@Example.com");
        }
        assertFalse(throttle.isLocked("1.2.3.4", "admin@example.com"));
        throttle.recordFailure("1.2.3.4", "admin@example.com");
        assertTrue(throttle.isLocked("1.2.3.4", "admin@example.com"));
        // Same account from another address is locked too, so guessing from many IPs does not help.
        assertTrue(throttle.isLocked("9.9.9.9", "ADMIN@example.com"));
        // A different account from another address is unaffected.
        assertFalse(throttle.isLocked("9.9.9.9", "someone@example.com"));
        throttle.recordSuccess("1.2.3.4", "admin@example.com");
        assertFalse(throttle.isLocked("1.2.3.4", "admin@example.com"));
    }
}
