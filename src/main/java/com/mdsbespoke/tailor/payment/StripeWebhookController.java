package com.mdsbespoke.tailor.payment;

import com.mdsbespoke.tailor.config.AppProperties;
import com.mdsbespoke.tailor.order.PaymentService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Where Stripe tells this server that something happened to a payment.
 * The address is public, so every call must carry Stripe's signature (checked with STRIPE_WEBHOOK_SECRET);
 * anything else is refused. Even then the call is only a nudge: the payment itself is read back from Stripe.
 */
@RestController
@RequestMapping("/api/v1/public/stripe")
public class StripeWebhookController {

    private static final Logger log = LoggerFactory.getLogger(StripeWebhookController.class);

    private final PaymentService payments;
    private final String webhookSecret;

    public StripeWebhookController(PaymentService payments, AppProperties properties) {
        this.payments = payments;
        this.webhookSecret = properties.stripe() == null ? null : properties.stripe().webhookSecret();
    }

    @PostMapping("/webhook")
    ResponseEntity<Void> receive(@RequestBody byte[] payload,
                                 @RequestHeader(name = "Stripe-Signature", required = false) String signature) {
        if (!StringUtils.hasText(webhookSecret)) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        if (!StripeSignature.isValid(payload, signature, webhookSecret, Instant.now().getEpochSecond())) {
            log.warn("Refused a webhook call without a valid Stripe signature");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        Map<String, Object> event = JsonParserFactory.getJsonParser().parseMap(new String(payload, StandardCharsets.UTF_8));
        String type = CheckoutSession.text(event.get("type"));
        Map<String, Object> object = CheckoutSession.map(CheckoutSession.map(event.get("data")).get("object"));
        String id = CheckoutSession.text(object.get("id"));
        if (type == null || id == null) {
            return ResponseEntity.ok().build();
        }
        // An error here answers 500, and Stripe then calls again later: no paid order is ever missed.
        switch (type) {
            case "checkout.session.completed", "checkout.session.async_payment_succeeded" -> payments.confirmSession(id);
            case "checkout.session.async_payment_failed" -> payments.noteFailure(id);
            case "charge.refunded" -> {
                String paymentIntent = CheckoutSession.text(object.get("payment_intent"));
                if (paymentIntent != null && Boolean.TRUE.equals(object.get("refunded"))) {
                    payments.markRefunded(paymentIntent);
                }
            }
            default -> log.debug("Stripe event {} needs no action", type);
        }
        return ResponseEntity.ok().build();
    }
}
