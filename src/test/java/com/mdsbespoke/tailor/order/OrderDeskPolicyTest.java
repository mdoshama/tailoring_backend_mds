package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mdsbespoke.tailor.admin.StaffRole;
import java.util.EnumSet;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderDeskPolicyTest {

    private static final UUID ME = UUID.randomUUID();
    private static final UUID SOMEONE = UUID.randomUUID();

    @Test
    void anAdminMayConfirmOrCancel() {
        assertEquals(EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
                OrderDeskPolicy.nextSteps(StaffRole.ADMIN, OrderStatus.SUBMITTED));
    }

    @Test
    void aTailorMovesOrdersForwardButNeverCancels() {
        assertEquals(EnumSet.of(OrderStatus.CONFIRMED), OrderDeskPolicy.nextSteps(StaffRole.TAILOR, OrderStatus.SUBMITTED));
        assertEquals(EnumSet.of(OrderStatus.READY), OrderDeskPolicy.nextSteps(StaffRole.TAILOR, OrderStatus.IN_PRODUCTION));
        for (OrderStatus status : OrderStatus.values()) {
            assertFalse(OrderDeskPolicy.nextSteps(StaffRole.TAILOR, status).contains(OrderStatus.CANCELLED));
        }
    }

    @Test
    void nobodyMovesAFinishedOrder() {
        assertTrue(OrderDeskPolicy.nextSteps(StaffRole.ADMIN, OrderStatus.DELIVERED).isEmpty());
        assertTrue(OrderDeskPolicy.nextSteps(StaffRole.TAILOR, OrderStatus.CANCELLED).isEmpty());
    }

    @Test
    void anAdminAssignsAnyoneAndATailorOnlyTakesFreeOrders() {
        assertTrue(OrderDeskPolicy.mayAssign(StaffRole.ADMIN, ME, SOMEONE, null));
        assertTrue(OrderDeskPolicy.mayAssign(StaffRole.ADMIN, ME, null, SOMEONE));
        assertTrue(OrderDeskPolicy.mayAssign(StaffRole.TAILOR, ME, null, ME));
        // Not someone else's order, not to someone else, and not back to nobody.
        assertFalse(OrderDeskPolicy.mayAssign(StaffRole.TAILOR, ME, SOMEONE, ME));
        assertFalse(OrderDeskPolicy.mayAssign(StaffRole.TAILOR, ME, null, SOMEONE));
        assertFalse(OrderDeskPolicy.mayAssign(StaffRole.TAILOR, ME, ME, null));
    }

    @Test
    void onlyAdminsSeeMoneyTotals() {
        assertTrue(OrderDeskPolicy.seesTotals(StaffRole.ADMIN));
        assertFalse(OrderDeskPolicy.seesTotals(StaffRole.TAILOR));
    }

    @Test
    void onlyAnAdminSeesTheCustomerAndTheMoney() {
        assertTrue(OrderDeskPolicy.seesCustomer(StaffRole.ADMIN));
        assertTrue(OrderDeskPolicy.seesMoney(StaffRole.ADMIN));
        assertFalse(OrderDeskPolicy.seesCustomer(StaffRole.TAILOR));
        assertFalse(OrderDeskPolicy.seesMoney(StaffRole.TAILOR));
    }

    @Test
    void aTailorIsNotShownDesignsThatHaveNotBeenPlaced() {
        assertFalse(OrderDeskPolicy.seesOrderAt(StaffRole.TAILOR, OrderStatus.PENDING_PAYMENT));
        assertTrue(OrderDeskPolicy.seesOrderAt(StaffRole.ADMIN, OrderStatus.PENDING_PAYMENT));
        for (OrderStatus status : EnumSet.complementOf(EnumSet.of(OrderStatus.PENDING_PAYMENT))) {
            assertTrue(OrderDeskPolicy.seesOrderAt(StaffRole.TAILOR, status));
        }
    }

    @Test
    void aTailorsHistoryLeavesOutPaymentsAndSystemNotes() {
        assertFalse(OrderDeskPolicy.seesEvent(StaffRole.TAILOR, OrderEventKind.PAYMENT, true));
        assertFalse(OrderDeskPolicy.seesEvent(StaffRole.TAILOR, OrderEventKind.NOTE, false));
        assertTrue(OrderDeskPolicy.seesEvent(StaffRole.TAILOR, OrderEventKind.NOTE, true));
        assertTrue(OrderDeskPolicy.seesEvent(StaffRole.TAILOR, OrderEventKind.STATUS, false));
        for (OrderEventKind kind : OrderEventKind.values()) {
            assertTrue(OrderDeskPolicy.seesEvent(StaffRole.ADMIN, kind, false));
        }
    }
}
