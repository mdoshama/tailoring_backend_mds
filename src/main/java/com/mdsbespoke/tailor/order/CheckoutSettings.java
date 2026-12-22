package com.mdsbespoke.tailor.order;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The shop's delivery charge, sales tax rate and new-order email address, read at checkout and changed by admins. */
@Service
@Transactional
public class CheckoutSettings {

    public record Input(
            @NotNull @DecimalMin("0.00") @DecimalMax("100000.00") @Digits(integer = 6, fraction = 2) BigDecimal deliveryCharge,
            @NotNull @DecimalMin("0.000") @DecimalMax("30.000") @Digits(integer = 2, fraction = 3) BigDecimal taxRatePercent,
            @Email @Size(max = 254) String orderEmail) {
    }

    public record View(BigDecimal deliveryCharge, BigDecimal taxRatePercent, String orderEmail) {
    }

    private final ShopSettingsRepository settings;

    public CheckoutSettings(ShopSettingsRepository settings) {
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public ShopSettings current() {
        return settings.findFirstByOrderByCreatedAtAsc()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The shop's checkout settings are missing."));
    }

    @Transactional(readOnly = true)
    public View view() {
        return view(current());
    }

    public View update(Input in) {
        ShopSettings s = current();
        s.setDeliveryCharge(in.deliveryCharge());
        s.setTaxRatePercent(in.taxRatePercent());
        s.setOrderEmail(in.orderEmail() == null || in.orderEmail().isBlank() ? null : in.orderEmail().trim().toLowerCase());
        return view(settings.saveAndFlush(s));
    }

    private static View view(ShopSettings s) {
        return new View(s.getDeliveryCharge(), s.getTaxRatePercent(), s.getOrderEmail());
    }
}
