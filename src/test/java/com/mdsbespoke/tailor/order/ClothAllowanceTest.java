package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mdsbespoke.tailor.catalogue.Garment;
import com.mdsbespoke.tailor.order.ClothAllowance.Body;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The same cases are checked in the browser's cloth-allowance.spec.ts: the two sums must agree. */
class ClothAllowanceTest {

    private static BigDecimal bd(String value) {
        return value == null ? null : new BigDecimal(value);
    }

    /** height, weight, chest, waist, hip, trouser waist, seat */
    private static Body body(String... v) {
        return new Body(bd(v[0]), bd(v[1]), bd(v[2]), bd(v[3]), bd(v[4]), bd(v[5]), bd(v[6]));
    }

    private static BigDecimal extra(Garment garment, Body body) {
        return ClothAllowance.of(garment, body).extraMetres();
    }

    @Test
    void aRegularSizeTakesNoExtra() {
        Body regular = body("178", "78", "102", "90", "100", "88", "100");
        for (Garment garment : Garment.values()) {
            assertEquals(bd("0.00"), extra(garment, regular), garment.name());
        }
        assertFalse(ClothAllowance.of(Garment.SUIT, regular).any());
        assertEquals(bd("0.00"), extra(Garment.JACKET, Body.UNKNOWN));
    }

    @Test
    void aLargeChestAddsToTheJacketAndShirtButNotTheTrousers() {
        Body large = body("178", null, "120", "104", "104", "100", "104");
        assertEquals(bd("0.25"), extra(Garment.JACKET, large));
        assertEquals(bd("0.25"), extra(Garment.SHIRT, large));
        assertEquals(bd("0.10"), extra(Garment.WAISTCOAT, large));
        assertEquals(bd("0.00"), extra(Garment.TROUSER, large));
        assertEquals(bd("0.25"), extra(Garment.SUIT, large));
        assertEquals(bd("0.35"), extra(Garment.THREE_PIECE, large));
        assertEquals(List.of("chest 120 cm"), ClothAllowance.of(Garment.JACKET, large).reasons());
    }

    @Test
    void theLimitsAreInclusive() {
        assertEquals(bd("0.00"), extra(Garment.JACKET, body(null, null, "116.9", null, null, null, null)));
        assertEquals(bd("0.25"), extra(Garment.JACKET, body(null, null, "117", null, null, null, null)));
        assertEquals(bd("0.50"), extra(Garment.JACKET, body(null, null, "132", null, null, null, null)));
        assertEquals(bd("0.00"), extra(Garment.TROUSER, body(null, null, null, null, null, "111.9", "100")));
        assertEquals(bd("0.25"), extra(Garment.TROUSER, body(null, null, null, null, null, "100", "112")));
        assertEquals(bd("0.50"), extra(Garment.TROUSER, body(null, null, null, null, null, "127", "120")));
        assertEquals(bd("0.00"), extra(Garment.SHIRT, body("189.9", null, "100", null, null, null, null)));
        assertEquals(bd("0.25"), extra(Garment.SHIRT, body("190", null, "100", null, null, null, null)));
        assertEquals(bd("0.50"), extra(Garment.SHIRT, body("200", null, "100", null, null, null, null)));
    }

    @Test
    void aWaistLargerThanTheChestCounts() {
        ClothAllowance.Result result = ClothAllowance.of(Garment.JACKET, body("175", null, "110", "124", null, null, null));
        assertEquals(bd("0.25"), result.extraMetres());
        assertEquals(List.of("waist 124 cm"), result.reasons());
    }

    @Test
    void aTallCustomerNeedsMoreForEveryPiece() {
        Body tall = body("193", "85", "104", "90", "100", "88", null);
        assertEquals(bd("0.25"), extra(Garment.JACKET, tall));
        assertEquals(bd("0.25"), extra(Garment.TROUSER, tall));
        assertEquals(bd("0.50"), extra(Garment.SUIT, tall));
        assertEquals(bd("0.60"), extra(Garment.THREE_PIECE, tall));
        assertEquals(List.of("height 193 cm"), ClothAllowance.of(Garment.SUIT, tall).reasons());
    }

    @Test
    void aSuitTakesItsSeatFromTheJacketsHip() {
        Body body = body("180", null, "108", "100", "118", "104", null);
        assertEquals(bd("0.25"), extra(Garment.SUIT, body));
        assertEquals(List.of("seat 118 cm"), ClothAllowance.of(Garment.SUIT, body).reasons());
    }

    @Test
    void heightAndWeightStandInWhenThereAreNoMeasurements() {
        // 105 kg at 175 cm is 34.3 kg per square metre; 115 kg is 37.6; 80 kg is 26.1.
        assertEquals(bd("0.00"), extra(Garment.JACKET, body("175", "80", null, null, null, null, null)));
        assertEquals(bd("0.25"), extra(Garment.JACKET, body("175", "105", null, null, null, null, null)));
        assertEquals(bd("0.50"), extra(Garment.JACKET, body("175", "115", null, null, null, null, null)));
        assertEquals(bd("1.00"), extra(Garment.SUIT, body("175", "115", null, null, null, null, null)));
        assertTrue(ClothAllowance.of(Garment.SUIT, body("175", "105", null, null, null, null, null)).reasons().get(0).startsWith("build"));
        // Exactly 30: 91.875 kg at 175 cm is not typed to that precision; 30 kg per square metre at 200 cm is 120 kg.
        assertEquals(bd("0.75"), extra(Garment.JACKET, body("200", "120", null, null, null, null, null)));
        assertEquals(bd("0.50"), extra(Garment.JACKET, body("200", "119.9", null, null, null, null, null)));
    }

    @Test
    void weightIsIgnoredOnceTheGirthIsKnown() {
        assertEquals(bd("0.00"), extra(Garment.JACKET, body("175", "115", "108", "100", null, null, null)));
    }

    @Test
    void aPieceTakesAtMostThreeSteps() {
        assertEquals(bd("0.75"), extra(Garment.JACKET, body("205", null, "140", null, null, null, null)));
        assertEquals(bd("0.30"), extra(Garment.WAISTCOAT, body("205", null, "140", null, null, null, null)));
    }
}
