package com.mdsbespoke.tailor.home;

import java.util.regex.Pattern;

/**
 * Where a home page button may lead: a page of this site, written as its path ("/design/suit").
 * Addresses of other sites are refused, so the home page can never send a customer somewhere else.
 */
public final class HomeLinks {

    private static final Pattern PATH = Pattern.compile("^/(?!/)[A-Za-z0-9/_\\-]*(\\?[A-Za-z0-9=&_\\-]*)?(#[A-Za-z0-9_\\-]*)?$");

    private HomeLinks() {
    }

    public static boolean allowed(String link) {
        return link != null && link.length() <= 200 && PATH.matcher(link).matches();
    }

    /** Trims a link; an empty one becomes null. */
    public static String normalise(String link) {
        if (link == null || link.isBlank()) {
            return null;
        }
        return link.trim();
    }
}
