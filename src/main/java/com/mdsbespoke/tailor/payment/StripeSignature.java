package com.mdsbespoke.tailor.payment;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Proves that a webhook call really came from Stripe. Stripe signs "{time}.{body}" with a secret only
 * it and this server know, and sends the result in the Stripe-Signature header ("t=...,v1=...").
 * Plain Java with no framework, so it is easy to test.
 */
public final class StripeSignature {

    /** Older calls are refused, so a captured call cannot be replayed later. */
    public static final long TOLERANCE_SECONDS = 300;

    private StripeSignature() {
    }

    public static boolean isValid(byte[] payload, String header, String secret, long nowEpochSeconds) {
        if (payload == null || header == null || secret == null || secret.isBlank()) {
            return false;
        }
        long timestamp = -1;
        List<String> signatures = new ArrayList<>();
        for (String part : header.split(",")) {
            int eq = part.indexOf('=');
            if (eq < 1) {
                continue;
            }
            String key = part.substring(0, eq).trim();
            String value = part.substring(eq + 1).trim();
            if ("t".equals(key)) {
                try {
                    timestamp = Long.parseLong(value);
                } catch (NumberFormatException e) {
                    return false;
                }
            } else if ("v1".equals(key)) {
                signatures.add(value);
            }
        }
        if (timestamp < 0 || signatures.isEmpty() || Math.abs(nowEpochSeconds - timestamp) > TOLERANCE_SECONDS) {
            return false;
        }
        byte[] expected = sign(timestamp, payload, secret).getBytes(StandardCharsets.US_ASCII);
        boolean match = false;
        for (String signature : signatures) {
            // Compared in constant time, so the answer leaks nothing about the right signature.
            match |= MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.US_ASCII));
        }
        return match;
    }

    /** The lower-case hex HMAC-SHA256 of "{timestamp}.{payload}". */
    static String sign(long timestamp, byte[] payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(mac.doFinal(payload));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 is not available", e);
        }
    }
}
