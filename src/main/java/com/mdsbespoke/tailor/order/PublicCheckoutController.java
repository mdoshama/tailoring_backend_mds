package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.config.AppProperties;
import com.mdsbespoke.tailor.payment.StripeClient;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the checkout which ways of paying the shop offers right now, and what it adds for delivery and tax. */
@RestController
@RequestMapping("/api/v1/public/checkout-options")
public class PublicCheckoutController {

    /** {@code deliveryCharge} and {@code taxRatePercent} are what the shop adds to an order today; 0 means none. */
    public record CheckoutOptions(boolean card, boolean cash, BigDecimal deliveryCharge, BigDecimal taxRatePercent) {
    }

    private final StripeClient stripe;
    private final AppProperties properties;
    private final CheckoutSettings settings;

    public PublicCheckoutController(StripeClient stripe, AppProperties properties, CheckoutSettings settings) {
        this.settings = settings;
        this.stripe = stripe;
        this.properties = properties;
    }

    @GetMapping
    CheckoutOptions options() {
        ShopSettings shop = settings.current();
        return new CheckoutOptions(stripe.configured(), properties.cashAllowed(), shop.getDeliveryCharge(), shop.getTaxRatePercent());
    }
}
