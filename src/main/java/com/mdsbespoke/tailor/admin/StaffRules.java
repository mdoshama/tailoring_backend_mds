package com.mdsbespoke.tailor.admin;

import java.util.UUID;

/**
 * The rules for changing staff accounts. Plain Java with no framework, so it is easy to test.
 * Only admins change accounts, and an admin can never switch off or demote their own account,
 * so there is always at least one working admin.
 */
public final class StaffRules {

    private StaffRules() {
    }

    /** Null when the change is allowed, otherwise the reason in words for the person making it. */
    public static String refusal(UUID actorId, UUID targetId, StaffRole currentRole, StaffRole newRole,
                                 boolean newEnabled) {
        if (!actorId.equals(targetId)) {
            return null;
        }
        if (!newEnabled) {
            return "You cannot switch off your own account. Ask another admin to do it.";
        }
        if (currentRole == StaffRole.ADMIN && newRole != StaffRole.ADMIN) {
            return "You cannot remove your own admin role. Ask another admin to do it.";
        }
        return null;
    }
}
