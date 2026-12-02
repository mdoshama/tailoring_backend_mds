package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PaymentAmountsTest {

    @Test
    void turnsDollarsIntoWholeCentsAndBack() {
        assertEquals(65600, PaymentAmounts.toCents(new BigDecimal("656.00")));
        assertEquals(69260, PaymentAmounts.toCents(new BigDecimal("692.6")));
        assertEquals(new BigDecimal("706.84"), PaymentAmounts.fromCents(70684));
        assertEquals(new BigDecimal("0.00"), PaymentAmounts.fromCents(0));
    }

    @Test
    void neverRoundsMoneySilently() {
        assertThrows(ArithmeticException.class, () -> PaymentAmounts.toCents(new BigDecimal("10.005")));
    }
}
