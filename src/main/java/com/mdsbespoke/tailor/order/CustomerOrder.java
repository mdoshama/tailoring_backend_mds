package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A customer's order. Named CustomerOrder because ORDER is a reserved word in SQL. */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "customer_order")
public class CustomerOrder extends BaseEntity {

    /** Readable reference such as MDS-1042. */
    @Column(name = "order_number", nullable = false, unique = true, updatable = false, length = 20)
    private String orderNumber;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /** The garments, before tax, delivery and any discount. */
    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    /** The sales tax rate the order is priced at, as a percentage; null when tax was worked out elsewhere (card) or never added. */
    @Column(name = "tax_rate_percent", precision = 6, scale = 3)
    private BigDecimal taxRatePercent;

    @Column(name = "shipping_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal shippingAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    /** What the customer pays: subtotal + tax + delivery - discount. */
    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 16)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    /** Empty until the customer chooses how to pay, at the end of checkout. */
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 8)
    private PaymentMethod paymentMethod;

    @Column(name = "paid_at")
    private Instant paidAt;

    /** Stripe's references for the payment page and the payment itself. Never card details. */
    @Column(name = "stripe_session_id", length = 255)
    private String stripeSessionId;

    @Column(name = "stripe_payment_intent", length = 255)
    private String stripePaymentIntent;

    @Column(name = "contact_name", nullable = false, length = 120)
    private String contactName;

    @Column(name = "contact_email", nullable = false, length = 254)
    private String contactEmail;

    // Phone and delivery address are given on the payment page, so they are empty until the order is paid.
    @Column(name = "contact_phone", length = 32)
    private String contactPhone;

    @Column(name = "ship_line1", length = 120)
    private String shipLine1;

    @Column(name = "ship_line2", length = 120)
    private String shipLine2;

    @Column(name = "ship_city", length = 80)
    private String shipCity;

    @Column(name = "ship_region", length = 80)
    private String shipRegion;

    @Column(name = "ship_postal_code", length = 16)
    private String shipPostalCode;

    @Column(name = "ship_country", length = 2)
    private String shipCountry;

    @Column(name = "customer_note", length = 1000)
    private String customerNote;

    /** The staff member working on this order, if anyone has been given it yet. */
    @Column(name = "assigned_to")
    private UUID assignedTo;

    /** When the bag was started; once the order is placed, when it was placed. */
    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo ASC")
    private List<OrderItem> items = new ArrayList<>();

    /**
     * Whether the customer may still change or cancel this order themselves: always before checkout is
     * finished, and for an order not yet paid for (cash) until the tailor confirms it. Once money has
     * been taken, or the tailor has confirmed, changes go through the shop.
     */
    public boolean customerMayChange() {
        return status == OrderStatus.PENDING_PAYMENT
                || (status == OrderStatus.SUBMITTED && paymentStatus == PaymentStatus.UNPAID);
    }

    CustomerOrder(String orderNumber, UUID customerId, String currency) {
        this.orderNumber = orderNumber;
        this.customerId = customerId;
        this.currency = currency;
        this.status = OrderStatus.PENDING_PAYMENT;
        this.placedAt = Instant.now();
    }
}
