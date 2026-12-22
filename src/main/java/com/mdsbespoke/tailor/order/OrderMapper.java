package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.order.OrderDtos.ContactView;
import com.mdsbespoke.tailor.order.OrderDtos.DeskView;
import com.mdsbespoke.tailor.order.OrderDtos.ItemView;
import com.mdsbespoke.tailor.order.OrderDtos.MeasurementView;
import com.mdsbespoke.tailor.order.OrderDtos.OptionView;
import com.mdsbespoke.tailor.order.OrderDtos.OrderSummary;
import com.mdsbespoke.tailor.order.OrderDtos.OrderView;
import com.mdsbespoke.tailor.order.OrderDtos.PaymentView;
import com.mdsbespoke.tailor.order.OrderDtos.PriceLineView;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Must be called inside a transaction: it reads the order's lazy collections. */
final class OrderMapper {

    private OrderMapper() {
    }

    /** {@code desk} is the staff-only part; pass null for the customer's own view. */
    static OrderView view(CustomerOrder o, DeskView desk) {
        return view(o, desk, false);
    }

    /** {@code mayRefund}: whether the person looking is staff who may return the customer's money. */
    static OrderView view(CustomerOrder o, DeskView desk, boolean mayRefund) {
        boolean staff = desk != null;
        // Staff who handle money may refund a card payment, or record that cash has been handed over.
        boolean cashDue = o.getPaymentMethod() == PaymentMethod.CASH && o.getPaymentStatus() == PaymentStatus.UNPAID
                && o.getStatus() != OrderStatus.CANCELLED && o.getStatus() != OrderStatus.PENDING_PAYMENT;
        PaymentView payment = new PaymentView(o.getPaymentStatus(), o.getPaymentMethod(), o.getSubtotal(), o.getTaxAmount(),
                o.getShippingAmount(), o.getDiscountAmount(), o.getTotal(), o.getPaidAt(), o.getTaxRatePercent(),
                staff ? o.getStripePaymentIntent() : null,
                staff && mayRefund && o.getPaymentStatus() == PaymentStatus.PAID && o.getStripePaymentIntent() != null,
                staff && mayRefund && cashDue);
        ContactView contact = new ContactView(o.getContactName(), o.getContactEmail(), o.getContactPhone(),
                o.getShipLine1(), o.getShipLine2(), o.getShipCity(), o.getShipRegion(), o.getShipPostalCode(),
                o.getShipCountry());
        return new OrderView(o.getId(), o.getOrderNumber(), o.getStatus(), o.getCurrency(), o.getTotal(),
                o.getPlacedAt(), o.getUpdatedAt(), o.customerMayChange(), contact,
                o.getCustomerNote(), payment, desk, o.getItems().stream().map(OrderMapper::view).toList());
    }

    /**
     * The order as a tailor receives it: what to make, with no prices, no payment, and nothing about
     * who the customer is or where they live. Left-out parts are null, never blanked-out text.
     */
    static OrderView workshopView(CustomerOrder o, DeskView desk) {
        return new OrderView(o.getId(), o.getOrderNumber(), o.getStatus(), o.getCurrency(), null,
                o.getPlacedAt(), o.getUpdatedAt(), false, null,
                o.getCustomerNote(), null, desk, o.getItems().stream().map(i -> view(i, false)).toList());
    }

    /** {@code staffNames} maps staff ids to names; pass an empty map for the customer's own list. */
    static OrderSummary summary(CustomerOrder o, Map<UUID, String> staffNames) {
        String assignee = o.getAssignedTo() == null ? null : staffNames.get(o.getAssignedTo());
        return new OrderSummary(o.getId(), o.getOrderNumber(), o.getStatus(), o.getCurrency(), o.getTotal(),
                o.getPlacedAt(), title(o), o.getContactName(), o.getContactEmail(), assignee, o.getPaymentStatus(),
                o.getPaymentMethod());
    }

    /** A line of the tailor's order list: no customer, no total, no payment. */
    static OrderSummary workshopSummary(CustomerOrder o, Map<UUID, String> staffNames) {
        String assignee = o.getAssignedTo() == null ? null : staffNames.get(o.getAssignedTo());
        return new OrderSummary(o.getId(), o.getOrderNumber(), o.getStatus(), o.getCurrency(), null,
                o.getPlacedAt(), title(o), null, null, assignee, null, null);
    }

    private static String title(CustomerOrder o) {
        return title(o.getItems().stream().map(OrderItem::getTitle).toList());
    }

    /** One line for a whole order: its first garment, and how many more there are. */
    static String title(List<String> garments) {
        if (garments.isEmpty()) {
            return "";
        }
        int more = garments.size() - 1;
        return garments.get(0) + (more == 0 ? "" : " and " + more + " more");
    }

    private static ItemView view(OrderItem i) {
        return view(i, true);
    }

    private static ItemView view(OrderItem i, boolean withPrices) {
        return new ItemView(i.getId(), i.getGarment(), i.getTitle(), i.getMeasurementMode(), i.getMeasurementUnit(),
                i.getOptions().stream()
                        .map(x -> new OptionView(x.getKey(), x.getName(), x.getValue(), x.getLabel(), x.getReferenceId()))
                        .toList(),
                i.getMeasurements().stream()
                        .map(x -> new MeasurementView(x.getCode(), x.getName(), x.getValueCm()))
                        .toList(),
                withPrices ? i.getPriceLines().stream().map(x -> new PriceLineView(x.getLabel(), x.getAmount())).toList() : List.of(),
                withPrices ? i.getTotal() : null);
    }
}
