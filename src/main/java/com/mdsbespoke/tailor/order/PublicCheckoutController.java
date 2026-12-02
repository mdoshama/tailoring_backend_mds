package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.config.AppProperties;
import com.mdsbespoke.tailor.payment.StripeClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the checkout which ways of paying the shop offers right now, so it only shows those. */
@RestController
@RequestMapping("/api/v1/public/checkout-options")
public class PublicCheckoutController {

    public record CheckoutOptions(boolean card, boolean cash) {
    }

    private final StripeClient stripe;
    private final AppProperties properties;

    public PublicCheckoutController(StripeClient stripe, AppProperties properties) {
        this.stripe = stripe;
        this.properties = properties;
    }

    @GetMapping
    CheckoutOptions options() {
        return new CheckoutOptions(stripe.configured(), properties.cashAllowed());
    }
}
