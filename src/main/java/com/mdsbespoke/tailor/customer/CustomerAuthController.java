package com.mdsbespoke.tailor.customer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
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

    /** How long a customer stays signed in without visiting. */
    static final Duration SESSION_LIFETIME = Duration.ofDays(30);

    public record CodeRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record VerifyRequest(@NotBlank @Email @Size(max = 254) String email,
                                @NotBlank @Pattern(regexp = "\\d{6}", message = "Enter the six-digit code.") String code) {
    }

    private final CustomerAuthService auth;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    public CustomerAuthController(CustomerAuthService auth) {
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

        // A fresh session id on sign-in prevents session fixation.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                customer.getId().toString(), null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        request.getSession().setMaxInactiveInterval((int) SESSION_LIFETIME.toSeconds());
        return CustomerProfile.of(customer);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }
}
