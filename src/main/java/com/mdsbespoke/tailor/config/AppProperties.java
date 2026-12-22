package com.mdsbespoke.tailor.config;

import com.mdsbespoke.tailor.auth.SessionPolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Application-specific settings bound from the {@code app.*} namespace.
 * Validated at startup: the app refuses to boot with a missing or invalid value.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(@Valid @NotNull Cors cors, @Valid @NotNull Media media, Admin admin, Mail mail,
                            Stripe stripe, String publicUrl, Checkout checkout, Cloudinary cloudinary,
                            Sessions sessions) {

    /** Browser origins allowed to call the API, e.g. https://mdsbespoke.com. Never "*". */
    public record Cors(@NotEmpty List<@NotBlank String> allowedOrigins) {
    }

    /**
     * Cloudinary, where the shop's photos are kept. The cloud name, API key and API secret come from the
     * environment only. With any of them empty, photos are kept in the uploads folder instead.
     */
    public record Cloudinary(String cloudName, String apiKey, String apiSecret, String folder) {
    }

    /** Where uploaded pictures are stored when Cloudinary is not set up (a developer's machine). */
    public record Media(@NotBlank String directory) {
    }

    /** Sender address for emails to customers, e.g. "MDs Bespoke Tailor <hello@mdsbespoketailor.com>". */
    public record Mail(String from) {
    }

    /**
     * Card payments. The secret key (sk_...) and the webhook signing secret (whsec_...) come from the
     * environment only. With no secret key the shop still takes orders but cannot take payment online.
     * Automatic tax needs Stripe Tax switched on in the Stripe account; it is on unless set to false.
     */
    public record Stripe(String secretKey, String webhookSecret, Boolean automaticTax) {
    }

    /** Ways of paying besides card. Cash on delivery is offered unless CASH_PAYMENTS is set to false. */
    public record Checkout(Boolean cashEnabled) {
    }

    public boolean cashAllowed() {
        return checkout == null || checkout.cashEnabled() == null || checkout.cashEnabled();
    }

    /** Where customers reach the site, e.g. https://www.mdsbespoketailor.com. Used for links back from payment and in emails. */
    public String siteUrl() {
        String url = publicUrl == null || publicUrl.isBlank() ? "http://localhost:4200" : publicUrl.trim();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    /**
     * How long people stay signed in. Each is optional; left out, staff are signed out after 24 hours away and
     * after 7 days whatever happens, customers after 30 days away and after 90 days.
     * {@code secureCookie}: send the session cookie over HTTPS only. On everywhere except a developer's machine.
     */
    public record Sessions(Duration staffIdle, Duration staffMax, Duration customerIdle, Duration customerMax, Boolean secureCookie) {
    }

    public SessionPolicy sessionPolicy() {
        SessionPolicy d = SessionPolicy.DEFAULT;
        if (sessions == null) {
            return d;
        }
        return new SessionPolicy(
                sessions.staffIdle() != null ? sessions.staffIdle() : d.staffIdle(),
                sessions.staffMax() != null ? sessions.staffMax() : d.staffMax(),
                sessions.customerIdle() != null ? sessions.customerIdle() : d.customerIdle(),
                sessions.customerMax() != null ? sessions.customerMax() : d.customerMax());
    }

    /** True unless switched off for local development, where the site runs on plain http://localhost. */
    public boolean secureCookies() {
        return sessions == null || sessions.secureCookie() == null || sessions.secureCookie();
    }

    /** Optional first-account bootstrap. Leave both empty once the account exists. */
    public record Admin(String bootstrapEmail, String bootstrapPassword) {
    }
}
