package com.mdsbespoke.tailor.customer;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Resolves the signed-in customer from the session. Every customer endpoint starts here, so a
 * customer can only ever read or change their own records.
 */
@Component
public class CurrentCustomer {

    private final CustomerRepository customers;

    public CurrentCustomer(CustomerRepository customers) {
        this.customers = customers;
    }

    public UUID id(Authentication authentication) {
        try {
            return UUID.fromString(authentication.getName());
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    /** The account behind the session; a deleted or disabled account is signed out. */
    public Customer require(Authentication authentication) {
        return customers.findById(id(authentication))
                .filter(Customer::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
