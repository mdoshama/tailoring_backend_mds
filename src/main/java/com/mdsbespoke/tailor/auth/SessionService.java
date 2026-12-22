package com.mdsbespoke.tailor.auth;

import com.mdsbespoke.tailor.config.AppProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sign-in sessions kept in the database. Signing in writes a row and sets the cookie; every request reads the row
 * back by the cookie's hash; signing out deletes it. Nothing is kept in the server's memory, so a restart or a new
 * release signs nobody out, and ending a session takes effect on that browser's next request.
 */
@Service
@Transactional
public class SessionService {

    public static final String COOKIE = "MDS_SESSION";

    private final AuthSessionRepository sessions;
    private final SessionPolicy policy;
    private final boolean secureCookie;

    public SessionService(AuthSessionRepository sessions, AppProperties properties) {
        this.sessions = sessions;
        this.policy = properties.sessionPolicy();
        this.secureCookie = properties.secureCookies();
    }

    /** Signs a browser in. Sessions of this kind that have already ended are cleared away at the same time. */
    public void start(SessionKind kind, UUID subjectId, HttpServletRequest request, HttpServletResponse response) {
        Instant now = Instant.now();
        sessions.deleteEnded(kind, now.minus(policy.idle(kind)), now.minus(policy.max(kind)));
        // Whatever this browser was signed in as before is over: one cookie, one session.
        token(request).ifPresent(old -> sessions.deleteByHash(Tokens.hash(old)));
        String token = Tokens.fresh();
        sessions.save(new AuthSession(Tokens.hash(token), kind, subjectId, now,
                limit(request.getHeader(HttpHeaders.USER_AGENT), 255), limit(request.getRemoteAddr(), 64)));
        setCookie(response, token, policy.max(kind));
    }

    /** The live session behind a request's cookie, if any. Marks it as seen, at most once a minute. */
    public Optional<AuthSession> current(HttpServletRequest request) {
        Optional<String> token = token(request);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        Instant now = Instant.now();
        Optional<AuthSession> session = sessions.findByTokenHash(Tokens.hash(token.get()))
                .filter(s -> policy.alive(s.getKind(), s.getCreatedAt(), s.getLastSeenAt(), now));
        session.filter(s -> SessionPolicy.shouldTouch(s.getLastSeenAt(), now)).ifPresent(s -> sessions.touch(s.getId(), now));
        return session;
    }

    /** Signs this browser out. */
    public void end(HttpServletRequest request, HttpServletResponse response) {
        token(request).ifPresent(t -> sessions.deleteByHash(Tokens.hash(t)));
        setCookie(response, "", Duration.ZERO);
    }

    /** Signs a person out everywhere except the browser making this request (used after a password change). */
    public int endOthers(SessionKind kind, UUID subjectId, HttpServletRequest request) {
        return sessions.deleteOthers(kind, subjectId, token(request).map(Tokens::hash).orElse(null));
    }

    /** Signs a person out everywhere (used when an admin resets their password or switches their account off). */
    public int endAll(SessionKind kind, UUID subjectId) {
        return sessions.deleteOthers(kind, subjectId, null);
    }

    private static Optional<String> token(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        for (Cookie cookie : cookies) {
            if (COOKIE.equals(cookie.getName()) && Tokens.wellFormed(cookie.getValue())) {
                return Optional.of(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    /** HttpOnly so scripts cannot read it, SameSite=Strict so other sites cannot send it, Secure outside local development. */
    private void setCookie(HttpServletResponse response, String value, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(COOKIE, value)
                .httpOnly(true).secure(secureCookie).sameSite("Strict").path("/").maxAge(maxAge).build().toString());
    }

    private static String limit(String value, int max) {
        return value == null ? null : value.length() <= max ? value : value.substring(0, max);
    }
}
