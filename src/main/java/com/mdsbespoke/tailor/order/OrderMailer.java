package com.mdsbespoke.tailor.order;

/** Tells a customer by email that their order has been placed and is with the tailor. */
public interface OrderMailer {

    /**
     * @param orderUrl the page on the site where the customer can follow the order
     * @throws IllegalStateException when email is not set up on this server
     */
    void sendConfirmation(CustomerOrder order, String itemTitle, String orderUrl);
}
