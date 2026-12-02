package com.mdsbespoke.tailor.admin;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class StaffRulesTest {

    private static final UUID ME = UUID.randomUUID();
    private static final UUID SOMEONE = UUID.randomUUID();

    @Test
    void anAdminMayChangeAnyoneElse() {
        assertNull(StaffRules.refusal(ME, SOMEONE, StaffRole.ADMIN, StaffRole.TAILOR, false));
    }

    @Test
    void nobodySwitchesOffTheirOwnAccount() {
        assertNotNull(StaffRules.refusal(ME, ME, StaffRole.ADMIN, StaffRole.ADMIN, false));
    }

    @Test
    void anAdminCannotRemoveTheirOwnAdminRole() {
        assertNotNull(StaffRules.refusal(ME, ME, StaffRole.ADMIN, StaffRole.TAILOR, true));
    }

    @Test
    void renamingYourselfIsFine() {
        assertNull(StaffRules.refusal(ME, ME, StaffRole.ADMIN, StaffRole.ADMIN, true));
    }
}
