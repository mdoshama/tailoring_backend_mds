package com.mdsbespoke.tailor.order;

import java.util.EnumSet;
import java.util.Set;

/** Where an order is on its way from the customer's design to the finished garment. */
public enum OrderStatus {
    /** The design is saved but not paid for yet. The customer may still change it, pay for it or cancel it. */
    PENDING_PAYMENT,
    /** Paid and waiting for the tailor to confirm it. */
    SUBMITTED,
    /** The tailor has checked cloth, measurements and price. */
    CONFIRMED,
    IN_PRODUCTION,
    READY,
    DELIVERED,
    CANCELLED;

    /** The steps staff may move an order to from here. Finished and cancelled orders stay as they are. */
    public Set<OrderStatus> next() {
        return switch (this) {
            // Only a payment moves an unpaid order on; staff can do no more than clear it away.
            case PENDING_PAYMENT -> EnumSet.of(CANCELLED);
            case SUBMITTED -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(IN_PRODUCTION, CANCELLED);
            case IN_PRODUCTION -> EnumSet.of(READY, CANCELLED);
            case READY -> EnumSet.of(DELIVERED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }
}
