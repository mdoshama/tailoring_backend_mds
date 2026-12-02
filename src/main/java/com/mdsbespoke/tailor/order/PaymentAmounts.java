package com.mdsbespoke.tailor.order;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money as Stripe counts it (whole cents) and as the shop stores it (dollars to two places). Plain Java, easy to test. */
public final class PaymentAmounts {

    private PaymentAmounts() {
    }

    /** 656.00 becomes 65600. Refuses amounts with a fraction of a cent rather than rounding money silently. */
    public static long toCents(BigDecimal dollars) {
        return dollars.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
    }

    /** 65600 becomes 656.00. */
    public static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }
}
