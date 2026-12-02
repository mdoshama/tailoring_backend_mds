package com.mdsbespoke.tailor.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class StripeSignatureTest {

    private static final String SECRET = "whsec_test_secret";
    private static final byte[] BODY = "{\"type\":\"checkout.session.completed\"}".getBytes(StandardCharsets.UTF_8);
    private static final long SENT = 1_800_000_000L;
    // HMAC-SHA256 of "1800000000.{body}" with the secret above, worked out independently.
    private static final String SIGNATURE = "c3f47bd727c047a94fad5d34321a19ac9101c674335257f71ab3f5c01995df28";

    @Test
    void matchesAnIndependentlyComputedSignature() {
        assertEquals(SIGNATURE, StripeSignature.sign(SENT, BODY, SECRET));
    }

    @Test
    void acceptsAGenuineCall() {
        assertTrue(StripeSignature.isValid(BODY, "t=" + SENT + ",v1=" + SIGNATURE, SECRET, SENT + 10));
        // Stripe may send several signatures while a secret is being rolled; one good one is enough.
        assertTrue(StripeSignature.isValid(BODY, "t=" + SENT + ",v1=deadbeef,v1=" + SIGNATURE + ",v0=old", SECRET, SENT));
    }

    @Test
    void refusesAChangedBodyOrTheWrongSecret() {
        byte[] changed = "{\"type\":\"charge.refunded\"}".getBytes(StandardCharsets.UTF_8);
        assertFalse(StripeSignature.isValid(changed, "t=" + SENT + ",v1=" + SIGNATURE, SECRET, SENT));
        assertFalse(StripeSignature.isValid(BODY, "t=" + SENT + ",v1=" + SIGNATURE, "whsec_other", SENT));
    }

    @Test
    void refusesAnOldCallSoItCannotBeReplayed() {
        assertFalse(StripeSignature.isValid(BODY, "t=" + SENT + ",v1=" + SIGNATURE, SECRET, SENT + 301));
    }

    @Test
    void refusesAMissingOrMalformedHeader() {
        assertFalse(StripeSignature.isValid(BODY, null, SECRET, SENT));
        assertFalse(StripeSignature.isValid(BODY, "", SECRET, SENT));
        assertFalse(StripeSignature.isValid(BODY, "v1=" + SIGNATURE, SECRET, SENT));
        assertFalse(StripeSignature.isValid(BODY, "t=soon,v1=" + SIGNATURE, SECRET, SENT));
        assertFalse(StripeSignature.isValid(BODY, "t=" + SENT + ",v1=" + SIGNATURE, "", SENT));
    }
}
