package com.mdsbespoke.tailor.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CheckoutSessionTest {

    /** A paid session as Stripe returns it (only the fields the shop reads). */
    private static Map<String, Object> paid() {
        return Map.of(
                "id", "cs_test_123", "status", "complete", "payment_status", "paid", "payment_intent", "pi_123",
                "client_reference_id", "0193a7b2-0000-7000-8000-000000000001",
                "amount_subtotal", 65600, "amount_total", 70684,
                "total_details", Map.of("amount_tax", 5084, "amount_shipping", 0, "amount_discount", 0),
                "customer_details", Map.of("name", "Alex Morgan", "phone", "+17605550142",
                        "address", Map.of("line1", "Billing St 1", "city", "San Diego", "state", "CA", "postal_code", "92101", "country", "US")),
                "shipping_details", Map.of("name", "Alex M. Morgan",
                        "address", Map.of("line1", "1200 Coast Hwy", "city", "Oceanside", "state", "CA", "postal_code", "92054", "country", "US")));
    }

    @Test
    void readsAmountsInCentsAndThePaymentState() {
        CheckoutSession s = CheckoutSession.from(paid());
        assertTrue(s.paid());
        assertFalse(s.open());
        assertEquals(65600, s.amountSubtotal());
        assertEquals(5084, s.amountTax());
        assertEquals(70684, s.amountTotal());
        assertEquals("pi_123", s.paymentIntent());
        assertEquals("0193a7b2-0000-7000-8000-000000000001", s.orderId());
    }

    @Test
    void prefersTheDeliveryNameAndAddressOverTheBillingOnes() {
        CheckoutSession s = CheckoutSession.from(paid());
        assertEquals("Alex M. Morgan", s.name());
        assertEquals("1200 Coast Hwy", s.address().line1());
        assertEquals("92054", s.address().postalCode());
        assertNull(s.address().line2());
        assertEquals("+17605550142", s.phone());
    }

    @Test
    void anOpenPageIsNotPaid() {
        CheckoutSession s = CheckoutSession.from(Map.of("id", "cs_test_9", "status", "open", "payment_status", "unpaid",
                "url", "https://checkout.stripe.com/c/pay/cs_test_9", "amount_subtotal", 65600L));
        assertTrue(s.open());
        assertFalse(s.paid());
        assertNull(s.address());
        assertEquals(0, s.amountTax());
    }

    @Test
    void aCompletedPageStillWaitingForAPayLaterPaymentIsNotPaid() {
        assertFalse(CheckoutSession.from(Map.of("status", "complete", "payment_status", "unpaid")).paid());
    }
}
