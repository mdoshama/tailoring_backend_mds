package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThreadColourTest {

    @Test
    void namesOneOfTheShopsOwnColours() {
        assertEquals("Burgundy (#6B1F2A)", ThreadColour.describe("#6b1f2a"));
        assertEquals("Gold (#C9A23F)", ThreadColour.describe("#C9A23F"));
    }

    @Test
    void describesAnyOtherColourByItsCodeAndTheNearestName() {
        assertEquals("Custom colour #1C2A4B, closest to navy", ThreadColour.describe("#1c2a4b"));
        assertEquals("Custom colour #FF0000, closest to red", ThreadColour.describe("#ff0000"));
        assertEquals("Custom colour #000000, closest to black", ThreadColour.describe("#000000"));
    }

    @Test
    void storesColoursInLowerCaseAndLeavesNoColourAlone() {
        assertEquals("#8a2433", ThreadColour.normalise("#8A2433"));
        assertNull(ThreadColour.normalise(null));
    }

    @Test
    void acceptsOnlySixDigitColours() {
        assertTrue("#8A2433".matches(ThreadColour.PATTERN));
        assertTrue(!"red".matches(ThreadColour.PATTERN));
        assertTrue(!"#fff".matches(ThreadColour.PATTERN));
        assertTrue(!"#8a2433;".matches(ThreadColour.PATTERN));
    }
}
