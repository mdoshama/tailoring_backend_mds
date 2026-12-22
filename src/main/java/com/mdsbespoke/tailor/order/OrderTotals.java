package com.mdsbespoke.tailor.order;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * What an order comes to: the garments, plus sales tax on the garments, plus the delivery charge.
 * Tax is a percentage of the garments only (delivery is not taxed), rounded half up to the cent.
 * Plain Java with no framework, so it is easy to test.
 */
public final class OrderTotals {

    public record Totals(BigDecimal subtotal, BigDecimal tax, BigDecimal delivery, BigDecimal total) {
    }

    private OrderTotals() {
    }

    /** A missing rate or charge counts as nothing. */
    public static Totals of(BigDecimal subtotal, BigDecimal taxRatePercent, BigDecimal deliveryCharge) {
        BigDecimal goods = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = taxRatePercent == null ? BigDecimal.ZERO.setScale(2)
                : goods.multiply(taxRatePercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal delivery = deliveryCharge == null ? BigDecimal.ZERO.setScale(2) : deliveryCharge.setScale(2, RoundingMode.HALF_UP);
        return new Totals(goods, tax, delivery, goods.add(tax).add(delivery));
    }
}
