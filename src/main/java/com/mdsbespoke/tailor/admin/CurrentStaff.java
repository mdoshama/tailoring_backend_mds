package com.mdsbespoke.tailor.admin;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Resolves the signed-in staff member from the session, so every action is tied to a real, enabled account. */
@Component
public class CurrentStaff {

    private final AdminUserRepository users;

    public CurrentStaff(AdminUserRepository users) {
        this.users = users;
    }

    public AdminUser require(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return users.findByEmailIgnoreCase(authentication.getName())
                .filter(AdminUser::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
