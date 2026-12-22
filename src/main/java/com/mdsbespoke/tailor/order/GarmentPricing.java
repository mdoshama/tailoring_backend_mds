package com.mdsbespoke.tailor.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * The price of one garment, worked out only from the shop's own figures:
 * cloth per metre x cloth metres + lining per metre x lining metres + buttons + making + canvas.
 * The cloth metres are the shop's figure for a regular size plus any extra for the customer's size
 * ({@link ClothAllowance}). Piping, thread colours and the monogram are included in the making price, in any colour.
 * The designer in the browser shows the same sum; this one is the price the order is placed at.
 * Plain Java with no framework, so it is easy to test.
 */
public final class GarmentPricing {

    public record Line(String label, BigDecimal amount) {
    }

    public record Quote(List<Line> lines, BigDecimal total) {
    }

    /**
     * Null means "not chosen" or "does not apply" (no line); zero means "included" (a line of 0.00).
     * {@code extraClothMetres} is the cloth added for the customer's size, zero for a regular size.
     * {@code canvasPrice} and {@code canvasLabel} are null for a garment with no canvas.
     */
    public record Inputs(BigDecimal makingPrice, BigDecimal canvasPrice, String canvasLabel, BigDecimal clothMetres,
                         BigDecimal extraClothMetres, BigDecimal liningMetres, BigDecimal clothPerMetre,
                         BigDecimal liningPerMetre, BigDecimal buttonsPerSet) {

        /** All the cloth the garment takes. */
        public BigDecimal clothToCut() {
            return clothMetres.add(extraClothMetres == null ? BigDecimal.ZERO : extraClothMetres);
        }
    }

    private GarmentPricing() {
    }

    public static Quote price(Inputs in) {
        List<Line> lines = new ArrayList<>();
        boolean extra = in.extraClothMetres() != null && in.extraClothMetres().signum() > 0;
        lines.add(new Line("Cloth, " + metres(in.clothToCut()) + " m"
                + (extra ? " (" + metres(in.extraClothMetres()) + " m extra for size)" : ""),
                money(in.clothPerMetre().multiply(in.clothToCut()))));
        if (in.liningPerMetre() != null) {
            lines.add(new Line("Lining, " + metres(in.liningMetres()) + " m", money(in.liningPerMetre().multiply(in.liningMetres()))));
        }
        if (in.buttonsPerSet() != null) {
            lines.add(new Line("Buttons", money(in.buttonsPerSet())));
        }
        lines.add(new Line("Making", money(in.makingPrice())));
        if (in.canvasPrice() != null) {
            lines.add(new Line(in.canvasLabel(), money(in.canvasPrice())));
        }
        BigDecimal total = lines.stream().map(Line::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Quote(List.copyOf(lines), money(total));
    }

    /**
     * The same garment made several times: every line and the total are multiplied, and each line says so
     * ("Cloth, 2 m x 3"). One garment is returned unchanged.
     */
    public static Quote times(Quote one, int quantity) {
        if (quantity <= 1) {
            return one;
        }
        BigDecimal n = BigDecimal.valueOf(quantity);
        List<Line> lines = one.lines().stream()
                .map(l -> new Line(l.label() + " x " + quantity, money(l.amount().multiply(n))))
                .toList();
        return new Quote(lines, money(one.total().multiply(n)));
    }

    static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** 1.80 is shown as "1.8", 2.00 as "2". */
    static String metres(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
