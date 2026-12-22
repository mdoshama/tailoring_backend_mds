package com.mdsbespoke.tailor.auth;

/** Who a sign-in session belongs to. Staff sessions are shorter than customers'. */
public enum SessionKind {
    STAFF,
    CUSTOMER
}
