package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrderTotalsTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void addsTaxOnTheGarmentsAndThenDelivery() {
        OrderTotals.Totals t = OrderTotals.of(bd("1200.00"), bd("7.750"), bd("25.00"));
        assertEquals(bd("93.00"), t.tax());
        assertEquals(bd("25.00"), t.delivery());
        assertEquals(bd("1318.00"), t.total());
    }

    @Test
    void roundsTaxHalfUpToTheCent() {
        // 333.33 x 7.75% = 25.833075; 0.10 x 5% = 0.005
        assertEquals(bd("25.83"), OrderTotals.of(bd("333.33"), bd("7.75"), bd("0")).tax());
        assertEquals(bd("0.01"), OrderTotals.of(bd("0.10"), bd("5"), bd("0")).tax());
    }

    @Test
    void nothingSetMeansNothingAdded() {
        OrderTotals.Totals t = OrderTotals.of(bd("830"), bd("0.000"), bd("0.00"));
        assertEquals(bd("0.00"), t.tax());
        assertEquals(bd("830.00"), t.total());
        assertEquals(bd("830.00"), OrderTotals.of(bd("830"), null, null).total());
    }
}
