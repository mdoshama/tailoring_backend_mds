package com.mdsbespoke.tailor.admin;

import com.mdsbespoke.tailor.auth.SessionKind;
import com.mdsbespoke.tailor.auth.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Login, logout and "who am I" for the admin portal. Sessions live in the database; the browser holds an HttpOnly cookie. */
@RestController
@RequestMapping("/api/v1/admin/auth")
public class AdminAuthController {

    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email,
                               @NotBlank @Size(max = 128) String password) {
    }

    public record Profile(String id, String email, String displayName, StaffRole role) {
    }

    public record PasswordChange(@NotBlank @Size(max = 128) String currentPassword,
                                 @NotBlank @Size(min = StaffService.MIN_PASSWORD_LENGTH, max = 128,
                                         message = "Use at least 12 characters.") String newPassword) {
    }

    private final AuthenticationManager authenticationManager;
    private final AdminUserRepository users;
    private final LoginThrottle throttle;
    private final StaffService staff;
    private final CurrentStaff current;
    private final SessionService sessions;

    public AdminAuthController(AuthenticationManager authenticationManager, AdminUserRepository users,
                               LoginThrottle throttle, StaffService staff, CurrentStaff current, SessionService sessions) {
        this.sessions = sessions;
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.throttle = throttle;
        this.staff = staff;
        this.current = current;
    }

    /** Lets the browser pick up the CSRF cookie before it submits the login form. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf() {
    }

    @PostMapping("/login")
    Profile login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        String email = body.email().trim();
        if (throttle.isLocked(ip, email)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Please wait 15 minutes and try again.");
        }
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, body.password()));
        } catch (AuthenticationException e) {
            throttle.recordFailure(ip, email);
            // Same message for "no such account", "wrong password" and "disabled".
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "The email or password is not correct.");
        }
        throttle.recordSuccess(ip, email);

        // A new session with a new random token on every sign-in.
        AdminUser user = users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        sessions.start(SessionKind.STAFF, user.getId(), request, response);
        staff.recordLogin(user.getEmail());
        return profile(user.getEmail());
    }

    /** Any staff member may change their own password; the current one must be given. */
    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@Valid @RequestBody PasswordChange body, Authentication authentication, HttpServletRequest request) {
        AdminUser me = current.require(authentication);
        staff.changeOwnPassword(me, body.currentPassword(), body.newPassword());
        // Anyone else who was signed in with the old password is signed out; this browser stays in.
        sessions.endOthers(SessionKind.STAFF, me.getId(), request);
    }

    /** Signs this account out on every other browser and device; this one stays signed in. */
    @PostMapping("/logout-others")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logoutOthers(Authentication authentication, HttpServletRequest request) {
        sessions.endOthers(SessionKind.STAFF, current.require(authentication).getId(), request);
    }

    @GetMapping("/me")
    Profile me(Authentication authentication) {
        return profile(authentication.getName());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request, HttpServletResponse response) {
        sessions.end(request, response);
    }

    private Profile profile(String email) {
        return users.findByEmailIgnoreCase(email)
                .map(u -> new Profile(u.getId().toString(), u.getEmail(), u.getDisplayName(), u.getRole()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
