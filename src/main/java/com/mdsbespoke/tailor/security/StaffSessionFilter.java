package com.mdsbespoke.tailor.security;

import com.mdsbespoke.tailor.admin.AdminUser;
import com.mdsbespoke.tailor.admin.AdminUserRepository;
import com.mdsbespoke.tailor.admin.StaffRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Checks a staff session against the account on every admin request. A session is made at sign-in and
 * would otherwise keep its role until it ends; with this, switching an account off or changing its role
 * takes effect on that person's very next click.
 * Not a Spring bean on purpose: SecurityConfig places it inside the security chain, after the session is read.
 */
public class StaffSessionFilter extends OncePerRequestFilter {

    private final AdminUserRepository users;

    public StaffSessionFilter(AdminUserRepository users) {
        this.users = users;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/v1/admin/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && isStaff(authentication) && !stillValid(authentication)) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean isStaff(Authentication authentication) {
        for (StaffRole role : StaffRole.values()) {
            if (has(authentication, role)) {
                return true;
            }
        }
        return false;
    }

    /** The account must still exist, be switched on, and hold the role this session was given. */
    private boolean stillValid(Authentication authentication) {
        return users.findByEmailIgnoreCase(authentication.getName())
                .filter(AdminUser::isEnabled)
                .filter(user -> has(authentication, user.getRole()))
                .isPresent();
    }

    private static boolean has(Authentication authentication, StaffRole role) {
        return authentication.getAuthorities().stream().anyMatch(a -> role.authority().equals(a.getAuthority()));
    }
}
