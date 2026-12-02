package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mdsbespoke.tailor.order.MeasurementCheck.InvalidMeasurementException;
import com.mdsbespoke.tailor.order.MeasurementCheck.Spec;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MeasurementCheckTest {

    private static final List<Spec> GUIDE = List.of(
            new Spec("chest", "Chest", new BigDecimal("70.0"), new BigDecimal("170.0"), true),
            new Spec("neck", "Neck", new BigDecimal("30.0"), new BigDecimal("55.0"), false));

    @Test
    void keepsTheGuidesOrderAndDropsCodesTheShopDoesNotAskFor() {
        var accepted = MeasurementCheck.check(GUIDE, Map.of(
                "neck", new BigDecimal("39.5"), "chest", new BigDecimal("101.6"), "shoe", new BigDecimal("27.0")));

        assertEquals(List.of("chest", "neck"), accepted.stream().map(MeasurementCheck.Accepted::code).toList());
    }

    @Test
    void optionalMeasurementsMayBeLeftOut() {
        assertEquals(1, MeasurementCheck.check(GUIDE, Map.of("chest", new BigDecimal("101.6"))).size());
    }

    @Test
    void refusesAMissingRequiredMeasurement() {
        var e = assertThrows(InvalidMeasurementException.class,
                () -> MeasurementCheck.check(GUIDE, Map.of("neck", new BigDecimal("39.5"))));
        assertEquals("Please add your chest measurement.", e.getMessage());
    }

    @Test
    void refusesAValueOutsideTheRange() {
        // 40 would be a chest in inches typed into a centimetre field.
        assertThrows(InvalidMeasurementException.class,
                () -> MeasurementCheck.check(GUIDE, Map.of("chest", new BigDecimal("40.0"))));
    }
}
