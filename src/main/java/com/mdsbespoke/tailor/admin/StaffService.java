package com.mdsbespoke.tailor.admin;

import com.mdsbespoke.tailor.auth.SessionKind;
import com.mdsbespoke.tailor.auth.SessionService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Staff accounts: who can sign in to the admin portal and what they may do there. */
@Service
@Transactional
public class StaffService {

    static final int MIN_PASSWORD_LENGTH = 12;

    public record StaffView(UUID id, String email, String displayName, StaffRole role, boolean enabled,
                            Instant lastLoginAt, Instant createdAt) {
    }

    public record NewStaff(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 80) String displayName,
            @NotNull StaffRole role,
            @NotBlank @Size(min = MIN_PASSWORD_LENGTH, max = 128, message = "Use at least 12 characters.") String password) {
    }

    public record StaffUpdate(
            @NotBlank @Size(max = 80) String displayName,
            @NotNull StaffRole role,
            boolean enabled) {
    }

    public record PasswordReset(
            @NotBlank @Size(min = MIN_PASSWORD_LENGTH, max = 128, message = "Use at least 12 characters.") String password) {
    }

    private final AdminUserRepository users;
    private final PasswordEncoder encoder;
    private final SessionService sessions;

    public StaffService(AdminUserRepository users, PasswordEncoder encoder, SessionService sessions) {
        this.sessions = sessions;
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<StaffView> list() {
        return users.findAllByOrderByDisplayNameAsc().stream().map(StaffService::view).toList();
    }

    public StaffView create(NewStaff in) {
        String email = in.email().trim().toLowerCase();
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Someone on the team already uses that email.");
        }
        AdminUser user = new AdminUser(email, encoder.encode(in.password()), in.displayName().trim(), in.role());
        return view(users.saveAndFlush(user));
    }

    public StaffView update(AdminUser actor, UUID id, StaffUpdate in) {
        AdminUser user = users.findById(id).orElseThrow(StaffService::notFound);
        String refusal = StaffRules.refusal(actor.getId(), user.getId(), user.getRole(), in.role(), in.enabled());
        if (refusal != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, refusal);
        }
        user.setDisplayName(in.displayName().trim());
        user.setRole(in.role());
        user.setEnabled(in.enabled());
        if (!in.enabled()) {
            // Switched off: signed out everywhere, now.
            sessions.endAll(SessionKind.STAFF, user.getId());
        }
        return view(users.saveAndFlush(user));
    }

    /** An admin sets a new password for someone who has forgotten theirs. */
    public void resetPassword(UUID id, PasswordReset in) {
        AdminUser user = users.findById(id).orElseThrow(StaffService::notFound);
        user.setPasswordHash(encoder.encode(in.password()));
        // Whoever was signed in with the old password is signed out everywhere.
        sessions.endAll(SessionKind.STAFF, user.getId());
    }

    public void changeOwnPassword(AdminUser actor, String currentPassword, String newPassword) {
        AdminUser user = users.findById(actor.getId()).orElseThrow(StaffService::notFound);
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Your current password is not correct.");
        }
        user.setPasswordHash(encoder.encode(newPassword));
    }

    public void recordLogin(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(u -> u.setLastLoginAt(Instant.now()));
    }

    static StaffView view(AdminUser u) {
        return new StaffView(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole(), u.isEnabled(),
                u.getLastLoginAt(), u.getCreatedAt());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found.");
    }
}
