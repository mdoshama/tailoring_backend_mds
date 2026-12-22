package com.mdsbespoke.tailor.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TokensTest {

    @Test
    void aFreshTokenIsWellFormedAndNeverRepeats() {
        String a = Tokens.fresh();
        String b = Tokens.fresh();
        assertTrue(Tokens.wellFormed(a));
        assertEquals(43, a.length());
        assertNotEquals(a, b);
    }

    @Test
    void anythingElseInTheCookieIsNotAToken() {
        assertFalse(Tokens.wellFormed(null));
        assertFalse(Tokens.wellFormed(""));
        assertFalse(Tokens.wellFormed("A".repeat(42)));
        assertFalse(Tokens.wellFormed("A".repeat(42) + "="));
        assertFalse(Tokens.wellFormed("A".repeat(42) + " "));
    }

    @Test
    void theHashIsSha256InHex() {
        // The well-known SHA-256 of "abc".
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Tokens.hash("abc"));
        assertNotEquals(Tokens.hash(Tokens.fresh()), Tokens.hash(Tokens.fresh()));
    }
}
