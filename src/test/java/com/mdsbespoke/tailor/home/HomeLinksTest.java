package com.mdsbespoke.tailor.home;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HomeLinksTest {

    @Test
    void allowsPagesOfThisSite() {
        assertTrue(HomeLinks.allowed("/"));
        assertTrue(HomeLinks.allowed("/design/suit"));
        assertTrue(HomeLinks.allowed("/design/three-piece"));
        assertTrue(HomeLinks.allowed("/design/jacket?fit=women"));
        assertTrue(HomeLinks.allowed("/faq#fit-guarantee"));
    }

    @Test
    void refusesOtherSitesAndScripts() {
        assertFalse(HomeLinks.allowed("https://example.com"));
        assertFalse(HomeLinks.allowed("//example.com"));
        assertFalse(HomeLinks.allowed("javascript:alert(1)"));
        assertFalse(HomeLinks.allowed("design/suit"));
        assertFalse(HomeLinks.allowed("/design/<script>"));
        assertFalse(HomeLinks.allowed(null));
    }

    @Test
    void trimsALinkAndTreatsAnEmptyOneAsNone() {
        assertEquals("/contact", HomeLinks.normalise("  /contact "));
        assertNull(HomeLinks.normalise("   "));
        assertNull(HomeLinks.normalise(null));
    }
}
