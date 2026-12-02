package com.mdsbespoke.tailor.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * The price of one garment, worked out only from the shop's own figures:
 * cloth per metre x cloth metres + lining per metre x lining metres + buttons + threads + making.
 * The designer in the browser shows the same sum; this one is the price the order is placed at.
 * Plain Java with no framework, so it is easy to test.
 */
public final class GarmentPricing {

    public record Line(String label, BigDecimal amount) {
    }

    public record Quote(List<Line> lines, BigDecimal total) {
    }

    /** Null means "not chosen" (no line); zero means "included" (a line of 0.00). */
    public record Inputs(BigDecimal makingPrice, BigDecimal clothMetres, BigDecimal liningMetres,
                         BigDecimal clothPerMetre, BigDecimal liningPerMetre, BigDecimal buttonsPerSet,
                         BigDecimal buttonholeThread, BigDecimal monogramThread) {
    }

    private GarmentPricing() {
    }

    public static Quote price(Inputs in) {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line("Cloth, " + metres(in.clothMetres()) + " m", money(in.clothPerMetre().multiply(in.clothMetres()))));
        if (in.liningPerMetre() != null) {
            lines.add(new Line("Lining, " + metres(in.liningMetres()) + " m", money(in.liningPerMetre().multiply(in.liningMetres()))));
        }
        if (in.buttonsPerSet() != null) {
            lines.add(new Line("Buttons", money(in.buttonsPerSet())));
        }
        if (in.buttonholeThread() != null && in.buttonholeThread().signum() > 0) {
            lines.add(new Line("Buttonhole thread", money(in.buttonholeThread())));
        }
        if (in.monogramThread() != null && in.monogramThread().signum() > 0) {
            lines.add(new Line("Monogram", money(in.monogramThread())));
        }
        lines.add(new Line("Making", money(in.makingPrice())));
        BigDecimal total = lines.stream().map(Line::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Quote(List.copyOf(lines), money(total));
    }

    static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** 1.80 is shown as "1.8", 2.00 as "2". */
    private static String metres(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
