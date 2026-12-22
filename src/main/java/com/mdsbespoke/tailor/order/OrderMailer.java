package com.mdsbespoke.tailor.order;

/** Sends the emails that go out when an order is placed. */
public interface OrderMailer {

    /**
     * Sends one plain-text email.
     * @throws IllegalStateException when email is not set up on this server
     */
    void send(String to, String subject, String text);
}
