package com.mdsbespoke.tailor.payment;

/** Stripe could not be reached, refused the request, or is not set up on this server. */
public class PaymentUnavailableException extends RuntimeException {

    public PaymentUnavailableException(String message) {
        super(message);
    }

    public PaymentUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
