package com.mdsbespoke.tailor.order;

/** Whether the customer's money has been collected for an order. */
public enum PaymentStatus {
    UNPAID,
    PAID,
    /** The whole payment was returned to the customer. */
    REFUNDED
}
