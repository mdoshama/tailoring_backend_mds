package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.admin.StaffRole;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * What each staff role may do to an order. Plain Java with no framework, so it is easy to test.
 * Tailors move orders forward and take work for themselves; cancelling an order and handing work
 * to someone else are decisions for an admin.
 *
 * <p>A tailor is told what to make and nothing more: the cloth, the design, the measurements and the
 * customer's note. Who the customer is, how to reach them, and anything about prices or payment are
 * for admins. These rules are applied on the server, so a tailor's browser never receives that data.
 */
public final class OrderDeskPolicy {

    private OrderDeskPolicy() {
    }

    /** The steps this role may move an order to from where it is now. */
    public static Set<OrderStatus> nextSteps(StaffRole role, OrderStatus current) {
        Set<OrderStatus> steps = current.next().isEmpty() ? EnumSet.noneOf(OrderStatus.class) : EnumSet.copyOf(current.next());
        if (role != StaffRole.ADMIN) {
            steps.remove(OrderStatus.CANCELLED);
        }
        return steps;
    }

    /**
     * Whether this staff member may set who works on an order.
     * An admin may choose anyone or no one. A tailor may only take an order nobody has yet.
     */
    public static boolean mayAssign(StaffRole role, UUID actorId, UUID currentAssignee, UUID newAssignee) {
        if (role == StaffRole.ADMIN) {
            return true;
        }
        return currentAssignee == null && actorId.equals(newAssignee);
    }

    /** Returning a customer's money is a decision for an admin. */
    public static boolean mayRefund(StaffRole role) {
        return role == StaffRole.ADMIN;
    }

    /** The customer's name, contact details and delivery address are for admins only. */
    public static boolean seesCustomer(StaffRole role) {
        return role == StaffRole.ADMIN;
    }

    /** Prices, totals and payments are for admins only. */
    public static boolean seesMoney(StaffRole role) {
        return role == StaffRole.ADMIN;
    }

    /** A design the customer has saved but not placed is not work yet, so only admins see it. */
    public static boolean seesOrderAt(StaffRole role, OrderStatus status) {
        return role == StaffRole.ADMIN || status != OrderStatus.PENDING_PAYMENT;
    }

    /**
     * Whether a line of an order's history is shown to this role. Tailors do not see payment lines,
     * or notes written by the system (these are about payments too).
     */
    public static boolean seesEvent(StaffRole role, OrderEventKind kind, boolean byStaff) {
        return role == StaffRole.ADMIN || (kind != OrderEventKind.PAYMENT && (kind != OrderEventKind.NOTE || byStaff));
    }

    /** Money figures across all orders are for admins only. */
    public static boolean seesTotals(StaffRole role) {
        return role == StaffRole.ADMIN;
    }
}
