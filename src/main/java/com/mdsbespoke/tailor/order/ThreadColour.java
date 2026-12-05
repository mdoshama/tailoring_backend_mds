package com.mdsbespoke.tailor.order;

import java.util.Locale;

/**
 * A thread colour the customer chose for buttonholes or a monogram. Customers may have any colour,
 * so an order stores the colour itself ("#rrggbb") and a description the workshop can read.
 * The named colours are the quick picks the designer offers (THREAD_COLOURS in jacket-options.ts).
 */
final class ThreadColour {

    static final String PATTERN = "^#[0-9a-fA-F]{6}$";

    private static final String[][] NAMED = {
            {"Ivory", "#efe9dc"}, {"White", "#f7f7f5"}, {"Cream", "#e6d9b8"}, {"Champagne", "#d8c39a"},
            {"Gold", "#c9a23f"}, {"Mustard", "#c79a1e"}, {"Yellow", "#e3c23c"}, {"Orange", "#d2691e"},
            {"Rust", "#a14a22"}, {"Red", "#a3242b"}, {"Burgundy", "#6b1f2a"}, {"Wine", "#4f1522"},
            {"Pink", "#d98aa0"}, {"Fuchsia", "#b0336f"}, {"Purple", "#5b2a6e"}, {"Lilac", "#a892c4"},
            {"Sky blue", "#7fa8c9"}, {"Royal blue", "#1f47a8"}, {"Navy", "#1c2a4a"}, {"Teal", "#1f6f73"},
            {"Turquoise", "#3fa9a3"}, {"Emerald", "#1f7a4d"}, {"Bottle green", "#1f4d3a"}, {"Olive", "#6b6a2f"},
            {"Sage", "#9aa88a"}, {"Tan", "#b08a5a"}, {"Brown", "#5a3a24"}, {"Chocolate", "#3a2418"},
            {"Silver grey", "#b9bcc2"}, {"Mid grey", "#7c7f86"}, {"Charcoal", "#3a3c42"}, {"Black", "#1b1b1d"},
    };

    private ThreadColour() {
    }

    /** The colour as it is stored: lower case. Null stays null (no colour chosen). */
    static String normalise(String colour) {
        return colour == null ? null : colour.toLowerCase(Locale.ROOT);
    }

    /**
     * What the workshop reads: "Burgundy (#6B1F2A)" for one of the named colours, otherwise the colour's
     * code and the named colour nearest to it, e.g. "Custom colour #8A2433, closest to red".
     */
    static String describe(String colour) {
        String wanted = normalise(colour);
        String code = wanted.toUpperCase(Locale.ROOT);
        String nearest = NAMED[0][0];
        int least = Integer.MAX_VALUE;
        for (String[] named : NAMED) {
            int distance = distance(wanted, named[1]);
            if (distance == 0) {
                return named[0] + " (" + code + ")";
            }
            if (distance < least) {
                least = distance;
                nearest = named[0];
            }
        }
        return "Custom colour " + code + ", closest to " + nearest.toLowerCase(Locale.ROOT);
    }

    /** How different two colours look, roughly: green counts most and blue least, as the eye sees them. */
    private static int distance(String a, String b) {
        int red = channel(a, 1) - channel(b, 1);
        int green = channel(a, 3) - channel(b, 3);
        int blue = channel(a, 5) - channel(b, 5);
        return 3 * red * red + 4 * green * green + 2 * blue * blue;
    }

    private static int channel(String colour, int at) {
        return Integer.parseInt(colour.substring(at, at + 2), 16);
    }
}
