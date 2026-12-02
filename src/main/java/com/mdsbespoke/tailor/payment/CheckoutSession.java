package com.mdsbespoke.tailor.payment;

import java.util.Map;

/**
 * The parts of a Stripe Checkout Session this shop uses, read from Stripe's JSON (API version
 * {@link StripeClient#API_VERSION}). Amounts are in cents. Plain Java, so it is easy to test.
 */
public record CheckoutSession(String id, String url, String status, String paymentStatus, String paymentIntent,
                              String orderId, long amountSubtotal, long amountTotal, long amountTax,
                              long amountShipping, long amountDiscount, String name, String phone, Address address) {

    public record Address(String line1, String line2, String city, String region, String postalCode, String country) {
    }

    /** Still waiting for the customer: its payment page can be opened again. */
    public boolean open() {
        return "open".equals(status);
    }

    /** The money has been collected. */
    public boolean paid() {
        return "complete".equals(status) && "paid".equals(paymentStatus);
    }

    public static CheckoutSession from(Map<String, Object> json) {
        Map<String, Object> totals = map(json.get("total_details"));
        Map<String, Object> customer = map(json.get("customer_details"));
        Map<String, Object> shipping = map(json.get("shipping_details"));
        // Delivery details when given; otherwise the billing details from the payment form.
        Map<String, Object> address = map(shipping.get("address"));
        if (address.isEmpty()) {
            address = map(customer.get("address"));
        }
        String name = text(shipping.get("name"));
        return new CheckoutSession(
                text(json.get("id")), text(json.get("url")), text(json.get("status")), text(json.get("payment_status")),
                text(json.get("payment_intent")), text(json.get("client_reference_id")),
                cents(json.get("amount_subtotal")), cents(json.get("amount_total")), cents(totals.get("amount_tax")),
                cents(totals.get("amount_shipping")), cents(totals.get("amount_discount")),
                name != null ? name : text(customer.get("name")), text(customer.get("phone")),
                address.isEmpty() ? null : new Address(text(address.get("line1")), text(address.get("line2")),
                        text(address.get("city")), text(address.get("state")), text(address.get("postal_code")),
                        text(address.get("country"))));
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> map(Object value) {
        return value instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    public static String text(Object value) {
        return value instanceof String s && !s.isBlank() ? s : null;
    }

    static long cents(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }
}
