package com.mdsbespoke.tailor.order;

/** How the customer chose to pay for an order. */
public enum PaymentMethod {
    /** In full at checkout, on Stripe's payment page. */
    CARD,
    /** In cash when the garment is delivered. The order goes to the tailor straight away, unpaid. */
    CASH
}
