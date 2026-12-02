package com.mdsbespoke.tailor.customer;

/** What the customer's own browser may know about their account. */
public record CustomerProfile(String id, String email, String fullName, String phone) {

    static CustomerProfile of(Customer c) {
        return new CustomerProfile(c.getId().toString(), c.getEmail(), c.getFullName(), c.getPhone());
    }
}
