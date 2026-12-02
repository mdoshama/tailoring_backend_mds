package com.mdsbespoke.tailor.order;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Checks the measurements a customer typed against what the shop asks for.
 * Plain Java with no framework, so it is easy to test.
 */
public final class MeasurementCheck {

    /** What the shop asks for: one row of the measurement guide. */
    public record Spec(String code, String name, BigDecimal minCm, BigDecimal maxCm, boolean required) {
    }

    public record Accepted(String code, String name, BigDecimal valueCm) {
    }

    /** Thrown with a message that can be shown to the customer as it is. */
    public static final class InvalidMeasurementException extends RuntimeException {
        public InvalidMeasurementException(String message) {
            super(message);
        }
    }

    private MeasurementCheck() {
    }

    /**
     * Returns the measurements in the guide's order. Codes the shop does not ask for are dropped;
     * a missing required one, or a value outside its range, is refused.
     */
    public static List<Accepted> check(List<Spec> specs, Map<String, BigDecimal> given) {
        List<Accepted> accepted = new ArrayList<>();
        for (Spec spec : specs) {
            BigDecimal value = given.get(spec.code());
            if (value == null) {
                if (spec.required()) {
                    throw new InvalidMeasurementException("Please add your " + spec.name().toLowerCase() + " measurement.");
                }
                continue;
            }
            if (value.compareTo(spec.minCm()) < 0 || value.compareTo(spec.maxCm()) > 0) {
                throw new InvalidMeasurementException(spec.name() + " looks wrong. Please measure again and check the unit.");
            }
            accepted.add(new Accepted(spec.code(), spec.name(), value));
        }
        return accepted;
    }
}
