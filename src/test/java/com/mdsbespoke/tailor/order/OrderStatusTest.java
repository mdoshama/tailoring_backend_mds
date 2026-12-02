package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void anOrderMovesForwardOneStepAtATimeOrIsCancelled() {
        assertEquals(EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED), OrderStatus.SUBMITTED.next());
        assertEquals(EnumSet.of(OrderStatus.DELIVERED), OrderStatus.READY.next());
    }

    @Test
    void finishedAndCancelledOrdersStayAsTheyAre() {
        assertTrue(OrderStatus.DELIVERED.next().isEmpty());
        assertTrue(OrderStatus.CANCELLED.next().isEmpty());
    }
}
