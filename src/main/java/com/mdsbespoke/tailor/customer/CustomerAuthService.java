package com.mdsbespoke.tailor.customer;

import com.mdsbespoke.tailor.admin.LoginThrottle;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Passwordless sign-in: a six-digit code is emailed, and the right code signs the customer in.
 * A first sign-in creates the account. Guessing is slowed three ways: a code dies after
 * {@value #MAX_ATTEMPTS} wrong tries, wrong tries lock the address and the account for a while,
 * and only a few codes can be requested per email and per address.
 */
@Service
public class CustomerAuthService {

    static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    static final int MAX_ATTEMPTS = 5;

    private static final Logger log = LoggerFactory.getLogger(CustomerAuthService.class);

    public enum RequestResult { SENT, TOO_MANY, UNAVAILABLE }

    private final CustomerRepository customers;
    private final LoginCodeRepository codes;
    private final CodeSender sender;
    private final PasswordEncoder encoder;
    private final LoginThrottle throttle;
    private final SecureRandom random = new SecureRandom();
    private final RequestLimiter perEmail = new RequestLimiter(5, Duration.ofMinutes(15));
    private final RequestLimiter perIp = new RequestLimiter(20, Duration.ofMinutes(15));

    public CustomerAuthService(CustomerRepository customers, LoginCodeRepository codes, CodeSender sender,
                               PasswordEncoder encoder, LoginThrottle throttle) {
        this.customers = customers;
        this.codes = codes;
        this.sender = sender;
        this.encoder = encoder;
        this.throttle = throttle;
    }

    /** One address, one account: trimmed and lower case. */
    public static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Sends a fresh code, replacing any earlier one. The answer never says whether the account exists. */
    @Transactional
    public RequestResult requestCode(String rawEmail, String ip) {
        String email = normalise(rawEmail);
        // Both limits are counted on every request, so neither can be probed without cost.
        boolean emailOk = perEmail.tryAcquire(email);
        boolean ipOk = perIp.tryAcquire(ip);
        if (!emailOk || !ipOk || throttle.isLocked(ip, email)) {
            return RequestResult.TOO_MANY;
        }
        Optional<Customer> existing = customers.findByEmail(email);
        if (existing.isPresent() && !existing.get().isEnabled()) {
            // A disabled account gets no code, and the caller cannot tell.
            return RequestResult.SENT;
        }
        String code = "%06d".formatted(random.nextInt(1_000_000));
        codes.deleteByEmail(email);
        codes.deleteByExpiresAtBefore(Instant.now().minus(Duration.ofDays(1)));
        codes.save(new LoginCode(email, encoder.encode(code), Instant.now().plus(CODE_LIFETIME)));
        try {
            sender.send(email, code);
        } catch (RuntimeException e) {
            log.error("Could not send a sign-in code: {}", e.getMessage());
            codes.deleteByEmail(email);
            return RequestResult.UNAVAILABLE;
        }
        return RequestResult.SENT;
    }

    /**
     * Checks a code. On success the code is used up and the customer (created if new) is returned.
     * Every failure looks the same to the caller.
     */
    @Transactional(noRollbackFor = InvalidCodeException.class)
    public Customer verify(String rawEmail, String code, String ip) {
        String email = normalise(rawEmail);
        if (throttle.isLocked(ip, email)) {
            throw new TooManyAttemptsException();
        }
        LoginCode login = codes.findFirstByEmailOrderByCreatedAtDesc(email).orElse(null);
        boolean usable = login != null && login.getConsumedAt() == null
                && login.getExpiresAt().isAfter(Instant.now()) && login.getAttempts() < MAX_ATTEMPTS;
        if (!usable || !encoder.matches(code, login.getCodeHash())) {
            if (usable) {
                login.setAttempts(login.getAttempts() + 1);
            }
            throttle.recordFailure(ip, email);
            throw new InvalidCodeException();
        }
        login.setConsumedAt(Instant.now());
        throttle.recordSuccess(ip, email);

        Customer customer = customers.findByEmail(email).orElseGet(() -> customers.save(new Customer(email)));
        if (!customer.isEnabled()) {
            throw new InvalidCodeException();
        }
        customer.setLastLoginAt(Instant.now());
        return customer;
    }

    /** The code was wrong, expired, already used, or never sent. */
    public static class InvalidCodeException extends RuntimeException {
    }

    public static class TooManyAttemptsException extends RuntimeException {
    }
}
