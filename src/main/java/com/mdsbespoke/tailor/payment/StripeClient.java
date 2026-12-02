package com.mdsbespoke.tailor.payment;

import com.mdsbespoke.tailor.config.AppProperties;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * The only class that talks to Stripe. It uses Stripe's HTTPS API directly with the secret key from
 * the environment (STRIPE_SECRET_KEY); the key is never logged and never sent to the browser.
 * Customers type their card on Stripe's own page, so card numbers never reach this server.
 */
@Component
public class StripeClient {

    /** Pinned so Stripe's replies keep the shape this code reads, whatever the account's default is. */
    static final String API_VERSION = "2024-06-20";
    /** Countries the shop delivers to; Stripe's payment page only accepts addresses in these. */
    static final List<String> DELIVERY_COUNTRIES = List.of("US", "CA", "GB");

    private static final Logger log = LoggerFactory.getLogger(StripeClient.class);

    /** What the shop asks Stripe to collect. Amounts are in cents. */
    public record CheckoutRequest(String orderId, String orderNumber, String itemName, long amountCents,
                                  String currency, String customerEmail, String successUrl, String cancelUrl) {
    }

    private final String secretKey;
    private final boolean automaticTax;
    private final RestClient http;

    public StripeClient(AppProperties properties) {
        AppProperties.Stripe stripe = properties.stripe();
        this.secretKey = stripe == null ? null : stripe.secretKey();
        this.automaticTax = stripe == null || stripe.automaticTax() == null || stripe.automaticTax();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.http = RestClient.builder().baseUrl("https://api.stripe.com").requestFactory(factory).build();
    }

    /** False until STRIPE_SECRET_KEY is set: the shop then takes orders but cannot take payment online. */
    public boolean configured() {
        return StringUtils.hasText(secretKey);
    }

    /**
     * Opens a Stripe-hosted payment page for one order: the order total, sales tax worked out by Stripe
     * from the delivery address, free delivery, and whichever payment methods the Stripe account has on
     * (cards, Apple Pay, Google Pay, Link, pay-later...).
     */
    public CheckoutSession createCheckout(CheckoutRequest in) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("mode", "payment");
        form.add("client_reference_id", in.orderId());
        form.add("customer_email", in.customerEmail());
        form.add("success_url", in.successUrl());
        form.add("cancel_url", in.cancelUrl());
        form.add("line_items[0][quantity]", "1");
        form.add("line_items[0][price_data][currency]", in.currency());
        form.add("line_items[0][price_data][unit_amount]", Long.toString(in.amountCents()));
        form.add("line_items[0][price_data][tax_behavior]", "exclusive");
        form.add("line_items[0][price_data][product_data][name]", in.itemName());
        form.add("line_items[0][price_data][product_data][description]", "Order " + in.orderNumber());
        form.add("automatic_tax[enabled]", Boolean.toString(automaticTax));
        for (int i = 0; i < DELIVERY_COUNTRIES.size(); i++) {
            form.add("shipping_address_collection[allowed_countries][" + i + "]", DELIVERY_COUNTRIES.get(i));
        }
        form.add("shipping_options[0][shipping_rate_data][type]", "fixed_amount");
        form.add("shipping_options[0][shipping_rate_data][display_name]", "Free delivery");
        form.add("shipping_options[0][shipping_rate_data][fixed_amount][amount]", "0");
        form.add("shipping_options[0][shipping_rate_data][fixed_amount][currency]", in.currency());
        form.add("phone_number_collection[enabled]", "true");
        form.add("billing_address_collection", "auto");
        form.add("allow_promotion_codes", "true");
        form.add("metadata[order_id]", in.orderId());
        form.add("metadata[order_number]", in.orderNumber());
        form.add("payment_intent_data[description]", "MDs Bespoke Tailor order " + in.orderNumber());
        form.add("payment_intent_data[receipt_email]", in.customerEmail());
        form.add("payment_intent_data[metadata][order_id]", in.orderId());
        form.add("payment_intent_data[metadata][order_number]", in.orderNumber());
        return CheckoutSession.from(post("/v1/checkout/sessions", form));
    }

    public CheckoutSession fetchCheckout(String sessionId) {
        requireConfigured();
        try {
            String body = http.get().uri("/v1/checkout/sessions/{id}", sessionId)
                    .headers(h -> {
                        h.setBearerAuth(secretKey);
                        h.set("Stripe-Version", API_VERSION);
                    })
                    .retrieve().body(String.class);
            return CheckoutSession.from(parse(body));
        } catch (RestClientException e) {
            throw failure("read the payment", e);
        }
    }

    /** Returns the whole payment to the customer's card. The key makes a repeated click refund only once. */
    public void refundInFull(String paymentIntent, String idempotencyKey) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("payment_intent", paymentIntent);
        form.add("reason", "requested_by_customer");
        post("/v1/refunds", form, idempotencyKey);
    }

    private Map<String, Object> post(String path, MultiValueMap<String, String> form) {
        return post(path, form, null);
    }

    private Map<String, Object> post(String path, MultiValueMap<String, String> form, String idempotencyKey) {
        requireConfigured();
        try {
            String body = http.post().uri(path)
                    .headers(h -> {
                        h.setBearerAuth(secretKey);
                        h.set("Stripe-Version", API_VERSION);
                        if (idempotencyKey != null) {
                            h.set("Idempotency-Key", idempotencyKey);
                        }
                    })
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve().body(String.class);
            return parse(body);
        } catch (RestClientException e) {
            throw failure("reach the payment service", e);
        }
    }

    private static Map<String, Object> parse(String json) {
        if (!StringUtils.hasText(json)) {
            throw new PaymentUnavailableException("Stripe sent an empty reply.");
        }
        return JsonParserFactory.getJsonParser().parseMap(json);
    }

    private void requireConfigured() {
        if (!configured()) {
            throw new PaymentUnavailableException("Stripe is not set up (STRIPE_SECRET_KEY is empty).");
        }
    }

    /** Stripe's own explanation goes to the server log for staff; the customer only sees a plain message. */
    private static PaymentUnavailableException failure(String doing, RestClientException e) {
        if (e instanceof RestClientResponseException r) {
            log.error("Stripe refused to {}: HTTP {} {}", doing, r.getStatusCode().value(), r.getResponseBodyAsString());
        } else {
            log.error("Could not {}: {}", doing, e.getMessage());
        }
        return new PaymentUnavailableException("Could not " + doing + ".", e);
    }
}
