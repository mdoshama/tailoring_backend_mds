package com.mdsbespoke.tailor.customer;

/** Delivers a one-time sign-in code to a customer. */
public interface CodeSender {

    /**
     * @throws IllegalStateException when email is not set up on this server
     */
    void send(String email, String code);
}
