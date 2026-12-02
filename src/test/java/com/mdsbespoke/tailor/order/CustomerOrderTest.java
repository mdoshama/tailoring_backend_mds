package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomerOrderTest {

    private static CustomerOrder order(OrderStatus status, PaymentStatus payment) {
        CustomerOrder order = new CustomerOrder("MDS-1001", UUID.randomUUID(), "USD");
        order.setStatus(status);
        order.setPaymentStatus(payment);
        return order;
    }

    @Test
    void anOrderStillInCheckoutCanBeChanged() {
        assertTrue(order(OrderStatus.PENDING_PAYMENT, PaymentStatus.UNPAID).customerMayChange());
    }

    @Test
    void aCashOrderCanBeChangedUntilTheTailorConfirmsIt() {
        assertTrue(order(OrderStatus.SUBMITTED, PaymentStatus.UNPAID).customerMayChange());
        assertFalse(order(OrderStatus.CONFIRMED, PaymentStatus.UNPAID).customerMayChange());
        assertFalse(order(OrderStatus.IN_PRODUCTION, PaymentStatus.UNPAID).customerMayChange());
    }

    @Test
    void anOrderThatHasBeenPaidForIsLocked() {
        assertFalse(order(OrderStatus.SUBMITTED, PaymentStatus.PAID).customerMayChange());
        assertFalse(order(OrderStatus.SUBMITTED, PaymentStatus.REFUNDED).customerMayChange());
    }

    @Test
    void finishedAndCancelledOrdersAreLocked() {
        assertFalse(order(OrderStatus.DELIVERED, PaymentStatus.UNPAID).customerMayChange());
        assertFalse(order(OrderStatus.CANCELLED, PaymentStatus.UNPAID).customerMayChange());
    }
}
