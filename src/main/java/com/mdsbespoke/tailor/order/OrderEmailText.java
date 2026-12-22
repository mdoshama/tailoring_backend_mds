package com.mdsbespoke.tailor.order;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * The words of the two emails sent when an order is placed: the customer's confirmation and the shop's notice.
 * Plain text, built from the order alone. Plain Java with no framework, so it is easy to test.
 */
public final class OrderEmailText {

    /** One garment: its title and the lines of its bill. */
    public record Garment(String title, List<GarmentPricing.Line> lines, BigDecimal total) {
    }

    /** Everything the emails say about an order. {@code paid} is false for cash still to be collected. */
    public record Summary(String orderNumber, String customerName, String customerEmail, String phone, String address,
                          String note, List<Garment> garments, BigDecimal subtotal, BigDecimal tax, BigDecimal taxRatePercent,
                          BigDecimal delivery, BigDecimal total, boolean paid) {
    }

    private OrderEmailText() {
    }

    public static String customerSubject(Summary o) {
        return "Your MDs Bespoke Tailor order " + o.orderNumber();
    }

    public static String shopSubject(Summary o) {
        return "New order " + o.orderNumber() + ": " + OrderMapper.title(o.garments().stream().map(Garment::title).toList());
    }

    public static String forCustomer(Summary o, String orderUrl) {
        return "Thank you" + (o.customerName() == null ? "" : ", " + o.customerName()) + ". Your order " + o.orderNumber()
                + " is with your tailor.\n\n"
                + bill(o)
                + "\nDeliver to:\n" + o.address() + "\n"
                + "\nWhat happens next: your tailor checks every detail of your design and measurements and contacts you"
                + " before any cloth is cut. Until then you can change or cancel the order from your account.\n"
                + "\nFollow your order and download your receipt here:\n" + orderUrl + "\n"
                + "\nMDs Bespoke Tailor\n";
    }

    public static String forShop(Summary o, String deskUrl) {
        return "A new order has been placed.\n\n"
                + "Order: " + o.orderNumber() + "\n"
                + "Customer: " + o.customerName() + ", " + o.customerEmail() + (o.phone() == null ? "" : ", " + o.phone()) + "\n"
                + "Deliver to: " + o.address() + "\n"
                + (o.note() == null ? "" : "Customer's note: " + o.note() + "\n")
                + "\n" + bill(o)
                + "\nOpen it on the order desk to confirm it and give it to a tailor:\n" + deskUrl + "\n";
    }

    /** Every garment with its lines, then what the order comes to. */
    static String bill(Summary o) {
        StringBuilder text = new StringBuilder();
        for (Garment g : o.garments()) {
            text.append(g.title()).append('\n');
            for (GarmentPricing.Line line : g.lines()) {
                text.append("  ").append(line.label()).append(": ")
                        .append(line.amount().signum() == 0 ? "Included" : money(line.amount())).append('\n');
            }
            text.append("  Garment total: ").append(money(g.total())).append("\n\n");
        }
        text.append("Subtotal: ").append(money(o.subtotal())).append('\n');
        if (o.tax().signum() > 0) {
            text.append("Sales tax").append(o.taxRatePercent() == null ? "" : " (" + o.taxRatePercent().stripTrailingZeros().toPlainString() + "%)")
                    .append(": ").append(money(o.tax())).append('\n');
        }
        text.append("Delivery: ").append(o.delivery().signum() == 0 ? "Free" : money(o.delivery())).append('\n');
        text.append(o.paid() ? "Total paid: " : "To pay in cash on delivery: ").append(money(o.total())).append('\n');
        return text.toString();
    }

    /** "$1,318.00": every price the shop shows is in US dollars. */
    static String money(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(amount);
    }
}
