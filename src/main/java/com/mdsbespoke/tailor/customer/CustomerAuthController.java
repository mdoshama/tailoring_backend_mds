package com.mdsbespoke.tailor.customer;

import com.mdsbespoke.tailor.auth.SessionKind;
import com.mdsbespoke.tailor.auth.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Customer sign-in by one-time email code. The session lives in the same HttpOnly cookie the
 * staff portal uses, but carries the CUSTOMER role only: it can never reach /api/v1/admin.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class CustomerAuthController {

    public record CodeRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record VerifyRequest(@NotBlank @Email @Size(max = 254) String email,
                                @NotBlank @Pattern(regexp = "\\d{6}", message = "Enter the six-digit code.") String code) {
    }

    private final CustomerAuthService auth;
    private final SessionService sessions;

    public CustomerAuthController(CustomerAuthService auth, SessionService sessions) {
        this.sessions = sessions;
        this.auth = auth;
    }

    /** Lets the browser pick up the CSRF cookie before its first POST. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf() {
    }

    /** Always 204 when a code may have been sent, whether or not the account exists. */
    @PostMapping("/code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void requestCode(@Valid @RequestBody CodeRequest body, HttpServletRequest request) {
        switch (auth.requestCode(body.email(), request.getRemoteAddr())) {
            case TOO_MANY -> throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many codes requested. Please wait 15 minutes and try again.");
            case UNAVAILABLE -> throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email just now. Please try again shortly.");
            case SENT -> { }
        }
    }

    @PostMapping("/verify")
    CustomerProfile verify(@Valid @RequestBody VerifyRequest body, HttpServletRequest request,
                           HttpServletResponse response) {
        Customer customer;
        try {
            customer = auth.verify(body.email(), body.code(), request.getRemoteAddr());
        } catch (CustomerAuthService.TooManyAttemptsException e) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Please wait 15 minutes and try again.");
        } catch (CustomerAuthService.InvalidCodeException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "That code is not correct or has expired.");
        }

        // A new session with a new random token on every sign-in.
        sessions.start(SessionKind.CUSTOMER, customer.getId(), request, response);
        return CustomerProfile.of(customer);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request, HttpServletResponse response) {
        sessions.end(request, response);
    }
}
