package com.mdsbespoke.tailor.auth;

import com.mdsbespoke.tailor.admin.AdminUser;
import com.mdsbespoke.tailor.admin.AdminUserRepository;
import com.mdsbespoke.tailor.customer.Customer;
import com.mdsbespoke.tailor.customer.CustomerRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Turns the session cookie into "who is asking" on every API request. The session row says which account; the
 * account is read each time, so switching a staff account off, or changing its role, takes effect on that
 * person's very next click, and a role is never trusted from the cookie.
 * Staff are known by their email and hold ROLE_ADMIN or ROLE_TAILOR; customers by their id and hold ROLE_CUSTOMER.
 * Not a Spring bean on purpose: SecurityConfig places it inside the security chain.
 */
public class SessionAuthFilter extends OncePerRequestFilter {

    private final SessionService sessions;
    private final AdminUserRepository staff;
    private final CustomerRepository customers;

    public SessionAuthFilter(SessionService sessions, AdminUserRepository staff, CustomerRepository customers) {
        this.sessions = sessions;
        this.staff = staff;
        this.customers = customers;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        sessions.current(request).flatMap(this::authentication).ifPresent(authentication -> {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
        });
        chain.doFilter(request, response);
    }

    private Optional<Authentication> authentication(AuthSession session) {
        if (session.getKind() == SessionKind.STAFF) {
            return staff.findById(session.getSubjectId()).filter(AdminUser::isEnabled)
                    .map(u -> token(u.getEmail(), u.getRole().authority()));
        }
        return customers.findById(session.getSubjectId()).filter(Customer::isEnabled)
                .map(c -> token(c.getId().toString(), "ROLE_CUSTOMER"));
    }

    private static Authentication token(String name, String authority) {
        return UsernamePasswordAuthenticationToken.authenticated(name, null, List.of(new SimpleGrantedAuthority(authority)));
    }
}
