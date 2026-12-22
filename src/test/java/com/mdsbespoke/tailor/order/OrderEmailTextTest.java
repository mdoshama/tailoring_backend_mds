package com.mdsbespoke.tailor.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderEmailTextTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static OrderEmailText.Summary order(String tax, String delivery, boolean paid) {
        return new OrderEmailText.Summary("MDS-1042", "Asha Rai", "asha@example.com", "+1 760 555 0100",
                "1 Main St, Oceanside, CA 92054, US", "Sleeves a little short.",
                List.of(new OrderEmailText.Garment("Bespoke suit in 4521",
                                List.of(new GarmentPricing.Line("Cloth, 3.5 m", bd("350.00")), new GarmentPricing.Line("Fused", bd("0.00"))), bd("950.00")),
                        new OrderEmailText.Garment("2 bespoke shirts in S-88", List.of(new GarmentPricing.Line("Making x 2", bd("180.00"))), bd("250.00"))),
                bd("1200.00"), bd(tax), bd("7.750"), bd(delivery), bd("1200.00").add(bd(tax)).add(bd(delivery)), paid);
    }

    @Test
    void theCustomerGetsEveryGarmentTheBillAndWhereItGoes() {
        String text = OrderEmailText.forCustomer(order("93.00", "25.00", false), "https://shop.example/account/orders/1");
        assertTrue(text.startsWith("Thank you, Asha Rai. Your order MDS-1042 is with your tailor."));
        assertTrue(text.contains("Bespoke suit in 4521\n  Cloth, 3.5 m: $350.00\n  Fused: Included\n  Garment total: $950.00"));
        assertTrue(text.contains("2 bespoke shirts in S-88"));
        assertTrue(text.contains("Subtotal: $1,200.00\nSales tax (7.75%): $93.00\nDelivery: $25.00\nTo pay in cash on delivery: $1,318.00"));
        assertTrue(text.contains("Deliver to:\n1 Main St, Oceanside, CA 92054, US"));
        assertTrue(text.contains("https://shop.example/account/orders/1"));
        assertEquals("Your MDs Bespoke Tailor order MDS-1042", OrderEmailText.customerSubject(order("0.00", "0.00", false)));
    }

    @Test
    void noTaxLineWhenNoneIsChargedAndFreeDeliverySaysSo() {
        String bill = OrderEmailText.bill(order("0.00", "0.00", true));
        assertFalse(bill.contains("Sales tax"));
        assertTrue(bill.contains("Delivery: Free\nTotal paid: $1,200.00"));
    }

    @Test
    void theShopGetsTheCustomerTheNoteAndALinkToTheDesk() {
        OrderEmailText.Summary o = order("93.00", "25.00", false);
        String text = OrderEmailText.forShop(o, "https://shop.example/admin/orders/1");
        assertEquals("New order MDS-1042: Bespoke suit in 4521 and 1 more", OrderEmailText.shopSubject(o));
        assertTrue(text.contains("Customer: Asha Rai, asha@example.com, +1 760 555 0100"));
        assertTrue(text.contains("Customer's note: Sleeves a little short."));
        assertTrue(text.contains("https://shop.example/admin/orders/1"));
    }
}
