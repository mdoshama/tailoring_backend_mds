package com.mdsbespoke.tailor.admin;

/** What a staff member may do. Add a role here, then say what it may reach in SecurityConfig. */
public enum StaffRole {
    /** Runs the shop: catalogue, prices, staff accounts and every order. */
    ADMIN,
    /** Works the order desk: sees orders, moves them on and writes workshop notes. */
    TAILOR;

    /** The name Spring Security knows this role by. */
    public String authority() {
        return "ROLE_" + name();
    }
}
