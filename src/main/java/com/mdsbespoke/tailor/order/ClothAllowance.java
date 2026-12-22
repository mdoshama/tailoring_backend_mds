package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.catalogue.Garment;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Extra cloth for a customer who is larger or taller than a regular size.
 * The shop's cloth figure for a garment (2.25 m for a jacket, say) is for a regular size; a 150 cm wide cloth
 * stops being enough as the chest, waist or seat grows, or as the customer gets taller.
 *
 * <p>Each piece of the garment is looked at on its own:
 * <ul>
 *   <li>top pieces (jacket, shirt, waistcoat) go by the larger of chest and waist: one step from 117 cm (46 in),
 *       two from 132 cm (52 in);</li>
 *   <li>trousers go by the larger of waist and seat: one step from 112 cm (44 in), two from 127 cm (50 in);</li>
 *   <li>height adds one step from 190 cm (6 ft 3 in) and two from 200 cm (6 ft 7 in);</li>
 *   <li>when no chest, waist or seat is known (the customer is to be measured at a fitting), height and weight
 *       stand in: one step from 30 kg per square metre of height, two from 36.</li>
 * </ul>
 * A piece takes at most three steps. A step is 0.25 m for a jacket, a shirt or trousers and 0.1 m for a waistcoat;
 * a suit is its jacket and its trousers, a three-piece suit adds its waistcoat.
 *
 * <p>The designer in the browser works out the same figure (cloth-allowance.ts); the two must stay the same,
 * because an order is refused when its total differs from the one the customer saw.
 * Plain Java with whole-number arithmetic, so it is exact and easy to test.
 */
public final class ClothAllowance {

    /** What is known about the customer, in centimetres and kilograms; any of it may be missing. */
    public record Body(BigDecimal heightCm, BigDecimal weightKg, BigDecimal chestCm, BigDecimal waistCm,
                       BigDecimal hipCm, BigDecimal trouserWaistCm, BigDecimal seatCm) {

        public static final Body UNKNOWN = new Body(null, null, null, null, null, null, null);
    }

    /** {@code extraMetres} has two decimals and is never negative. {@code reasons} says why, for the workshop. */
    public record Result(BigDecimal extraMetres, List<String> reasons) {

        public boolean any() {
            return extraMetres.signum() > 0;
        }
    }

    private static final int MAX_STEPS = 3;
    /** Hundredths of a metre for each step of each piece. */
    private static final int BODY_STEP = 25;
    private static final int WAISTCOAT_STEP = 10;

    private ClothAllowance() {
    }

    public static Result of(Garment garment, Body body) {
        int height = tenths(body.heightCm());
        int weight = tenths(body.weightKg());
        int upper = Math.max(tenths(body.chestCm()), tenths(body.waistCm()));
        // A suit asks for the trouser waist by its own name and takes the jacket's hip as the seat.
        int lowerWaist = body.trouserWaistCm() != null ? tenths(body.trouserWaistCm()) : tenths(body.waistCm());
        int lowerSeat = body.seatCm() != null ? tenths(body.seatCm()) : tenths(body.hipCm());
        int lower = Math.max(lowerWaist, lowerSeat);

        int build = buildSteps(height, weight);
        int tall = height >= 2000 ? 2 : height >= 1900 ? 1 : 0;
        int top = upper > 0 ? (upper >= 1320 ? 2 : upper >= 1170 ? 1 : 0) : build;
        int legs = lower > 0 ? (lower >= 1270 ? 2 : lower >= 1120 ? 1 : 0) : build;
        int topSteps = Math.min(MAX_STEPS, top + tall);
        int legSteps = Math.min(MAX_STEPS, legs + tall);

        int hundredths = switch (garment) {
            case JACKET, SHIRT -> topSteps * BODY_STEP;
            case WAISTCOAT -> topSteps * WAISTCOAT_STEP;
            case TROUSER -> legSteps * BODY_STEP;
            case SUIT -> topSteps * BODY_STEP + legSteps * BODY_STEP;
            case THREE_PIECE -> topSteps * BODY_STEP + legSteps * BODY_STEP + topSteps * WAISTCOAT_STEP;
        };

        boolean hasTop = garment != Garment.TROUSER;
        boolean hasLegs = garment == Garment.TROUSER || garment == Garment.SUIT || garment == Garment.THREE_PIECE;
        List<String> reasons = new ArrayList<>();
        if (hasTop && upper > 0 && top > 0) {
            reasons.add((tenths(body.chestCm()) >= tenths(body.waistCm()) ? "chest " : "waist ") + cm(upper));
        }
        if (hasLegs && lower > 0 && legs > 0) {
            reasons.add((lowerWaist >= lowerSeat ? "trouser waist " : "seat ") + cm(lower));
        }
        if (build > 0 && ((hasTop && upper == 0) || (hasLegs && lower == 0))) {
            reasons.add("build, from height " + cm(height) + " and weight " + one(weight) + " kg");
        }
        if (tall > 0) {
            reasons.add("height " + cm(height));
        }
        return new Result(BigDecimal.valueOf(hundredths, 2), hundredths == 0 ? List.of() : List.copyOf(reasons));
    }

    /** Weight for height, used only when no girth is known. 30 kg per square metre of height is one step, 36 is two. */
    private static int buildSteps(int heightTenthsCm, int weightTenthsKg) {
        if (heightTenthsCm <= 0 || weightTenthsKg <= 0) {
            return 0;
        }
        // kg / m^2 = (w / 10) / (h / 1000)^2 = w * 100000 / h^2, compared without dividing.
        long left = weightTenthsKg * 100_000L;
        long square = (long) heightTenthsCm * heightTenthsCm;
        return left >= 36 * square ? 2 : left >= 30 * square ? 1 : 0;
    }

    /** A value in tenths, rounded half up; 0 when it is missing. */
    private static int tenths(BigDecimal value) {
        return value == null ? 0 : value.movePointRight(1).setScale(0, java.math.RoundingMode.HALF_UP).intValueExact();
    }

    private static String one(int tenths) {
        return BigDecimal.valueOf(tenths, 1).stripTrailingZeros().toPlainString();
    }

    private static String cm(int tenths) {
        return one(tenths) + " cm";
    }
}
