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
    void addsClothLiningButtonsAndMaking() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("450.00"), null, null, bd("1.80"), bd("0.00"), bd("1.20"), bd("95.00"), bd("18.00"), bd("25.00")));

        assertEquals(List.of("Cloth, 1.8 m", "Lining, 1.2 m", "Buttons", "Making"),
                quote.lines().stream().map(GarmentPricing.Line::label).toList());
        // 171.00 + 21.60 + 25.00 + 450.00
        assertEquals(bd("667.60"), quote.total());
    }

    @Test
    void includedItemsStayOnTheBillAtZero() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("400.00"), null, null, bd("2.00"), bd("0.00"), bd("1.00"), bd("80.00"), bd("0.00"), bd("0.00")));

        assertEquals(List.of("Cloth, 2 m", "Lining, 1 m", "Buttons", "Making"),
                quote.lines().stream().map(GarmentPricing.Line::label).toList());
        assertEquals(bd("0.00"), quote.lines().get(1).amount());
        assertEquals(bd("560.00"), quote.total());
    }

    @Test
    void leavesOutLiningAndButtonsThatWereNotChosen() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("300.00"), null, null, bd("1.75"), bd("0.00"), bd("1.10"), bd("61.99"), null, null));

        assertEquals(2, quote.lines().size());
        // 61.99 x 1.75 = 108.4825, rounded half up to the cent
        assertEquals(bd("108.48"), quote.lines().get(0).amount());
        assertEquals(bd("408.48"), quote.total());
    }

    @Test
    void roundsHalfCentsUp() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("0.00"), null, null, bd("1.50"), bd("0.00"), bd("0.00"), bd("33.33"), null, null));

        // 33.33 x 1.5 = 49.995
        assertEquals(bd("50.00"), quote.lines().get(0).amount());
    }

    @Test
    void severalAlikeMultiplyEveryLineAndTheTotal() {
        GarmentPricing.Quote one = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("90.00"), null, null, bd("2.00"), bd("0.00"), bd("0.00"), bd("33.33"), null, bd("12.50")));
        GarmentPricing.Quote three = GarmentPricing.times(one, 3);

        assertEquals(List.of("Cloth, 2 m x 3", "Buttons x 3", "Making x 3"),
                three.lines().stream().map(GarmentPricing.Line::label).toList());
        // (66.66 + 12.50 + 90.00) x 3
        assertEquals(bd("507.48"), three.total());
        assertEquals(three.total(), three.lines().stream().map(GarmentPricing.Line::amount).reduce(BigDecimal.ZERO, BigDecimal::add));
        assertEquals(one, GarmentPricing.times(one, 1));
    }

    @Test
    void aCanvasIsItsOwnLineAfterTheMaking() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("400.00"), bd("150.00"), "Half canvas", bd("2.25"), bd("0.00"), bd("1.50"), bd("100.00"), bd("20.00"), bd("25.00")));

        assertEquals(List.of("Cloth, 2.25 m", "Lining, 1.5 m", "Buttons", "Making", "Half canvas"),
                quote.lines().stream().map(GarmentPricing.Line::label).toList());
        // 225.00 + 30.00 + 25.00 + 400.00 + 150.00
        assertEquals(bd("830.00"), quote.total());
    }

    @Test
    void anIncludedCanvasStaysOnTheBillAtZero() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("400.00"), bd("0.00"), "Fused", bd("2.25"), bd("0.00"), bd("1.50"), bd("100.00"), null, null));

        assertEquals(List.of("Cloth, 2.25 m", "Making", "Fused"), quote.lines().stream().map(GarmentPricing.Line::label).toList());
        assertEquals(bd("625.00"), quote.total());
    }

    @Test
    void extraClothForSizeIsChargedAndNamedOnTheClothLine() {
        GarmentPricing.Quote quote = GarmentPricing.price(new GarmentPricing.Inputs(
                bd("300.00"), null, null, bd("1.50"), bd("0.25"), bd("0.00"), bd("80.00"), null, null));

        assertEquals("Cloth, 1.75 m (0.25 m extra for size)", quote.lines().get(0).label());
        // 80.00 x 1.75
        assertEquals(bd("140.00"), quote.lines().get(0).amount());
        assertEquals(bd("440.00"), quote.total());
    }
}
