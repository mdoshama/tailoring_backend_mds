package com.mdsbespoke.tailor.order;

/** The kinds of entry in an order's history. */
public enum OrderEventKind {
    PLACED,
    /** The customer changed the design, measurements or delivery details before it was confirmed. */
    CUSTOMER_CHANGED,
    /** The order moved from one step to another. */
    STATUS,
    ASSIGNED,
    /** Money: paid, refunded, or a payment that failed. */
    PAYMENT,
    /** A workshop note. Customers never see these. */
    NOTE
}
