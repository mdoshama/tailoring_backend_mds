package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class GarmentPricingTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void addsClothLiningButtonsThreadsAndMaking() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("450.00"), bd("1.80"), bd("1.20"), bd("95.00"), bd("18.00"), bd("25.00"), bd("10.00"), bd("15.00")));

        assertEquals(List.of("Cloth, 1.8 m", "Lining, 1.2 m", "Buttons", "Buttonhole thread", "Monogram", "Making"),
                quote.lines().stream().map(GarmentPricing.Line::label).toList());
        // 171.00 + 21.60 + 25.00 + 10.00 + 15.00 + 450.00
        assertEquals(bd("692.60"), quote.total());
    }

    @Test
    void includedItemsStayOnTheBillAtZeroAndFreeThreadsAreLeftOff() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("400.00"), bd("2.00"), bd("1.00"), bd("80.00"), bd("0.00"), bd("0.00"), bd("0.00"), null));

        assertEquals(List.of("Cloth, 2 m", "Lining, 1 m", "Buttons", "Making"),
                quote.lines().stream().map(GarmentPricing.Line::label).toList());
        assertEquals(bd("0.00"), quote.lines().get(1).amount());
        assertEquals(bd("560.00"), quote.total());
    }

    @Test
    void leavesOutLiningAndButtonsThatWereNotChosen() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("300.00"), bd("1.75"), bd("1.10"), bd("61.99"), null, null, null, null));

        assertEquals(2, quote.lines().size());
        // 61.99 x 1.75 = 108.4825, rounded half up to the cent
        assertEquals(bd("108.48"), quote.lines().get(0).amount());
        assertEquals(bd("408.48"), quote.total());
    }

    @Test
    void roundsHalfCentsUp() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("0.00"), bd("1.50"), bd("0.00"), bd("33.33"), null, null, null, null));

        // 33.33 x 1.5 = 49.995
        assertEquals(bd("50.00"), quote.lines().get(0).amount());
    }
}
