package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.catalogue.Construction;
import com.mdsbespoke.tailor.catalogue.Garment;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for orders. Entities are never returned directly. */
public final class OrderDtos {

    private OrderDtos() {
    }

    // ---------- requests ----------

    /** A style choice that is not stock, e.g. key "lapel", name "Lapel", value "peak", label "Peak". */
    public record OptionInput(
            @NotBlank @Size(max = 40) @Pattern(regexp = "^[A-Za-z][A-Za-z0-9]*$") String key,
            @NotBlank @Size(max = 60) String name,
            @NotBlank @Size(max = 80) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String value,
            @NotBlank @Size(max = 200) String label) {
    }

    /** Who to deliver to and how to reach them, given by a customer paying with cash. (Card payers give it to Stripe.) */
    public record ContactInput(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 32) @Pattern(regexp = "^[+0-9 ()-]{6,32}$", message = "Enter a valid phone number.") String phone,
            @NotBlank @Size(max = 120) String line1,
            @Size(max = 120) String line2,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Size(max = 80) String region,
            @NotBlank @Size(max = 16) @Pattern(regexp = "^[A-Za-z0-9 -]{3,16}$", message = "Enter a valid ZIP or postal code.") String postalCode,
            @NotBlank @Pattern(regexp = "^[A-Z]{2}$", message = "Choose a country.") String country) {
    }

    /**
     * Finishes checkout with cash on delivery. {@code expectedTotal} is the total the customer was shown, delivery
     * and tax included: the order is refused if the shop's figure is different.
     */
    public record CashOrderInput(@NotNull @Valid ContactInput contact, @Size(max = 1000) String note,
                                 @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal expectedTotal) {
    }

    public record MeasurementInput(
            @NotBlank @Size(max = 40) String code,
            @NotNull @DecimalMin("1.0") @DecimalMax("400.0") @Digits(integer = 3, fraction = 1) BigDecimal valueCm) {
    }

    /**
     * One garment, designed by the customer. Stock is named by id only: names and prices are always
     * read from the catalogue on the server, never taken from the browser. The delivery address, phone
     * and any note are not asked for here: the customer gives them once, at checkout.
     */
    public record OrderInput(
            @NotNull Garment garment,
            @NotNull Construction construction,
            @NotNull UUID fabricId,
            UUID liningId,
            UUID buttonId,
            /** Any colour the customer likes; null for piping cut from the lining. Included in the price. */
            @Pattern(regexp = ThreadColour.PATTERN, message = "Choose a colour for the piping.") String pipingColour,
            /** Any colour the customer likes; null for thread matched to the cloth. */
            @Pattern(regexp = ThreadColour.PATTERN, message = "Choose a colour for the buttonhole thread.") String buttonholeThreadColour,
            @Pattern(regexp = ThreadColour.PATTERN, message = "Choose a colour for the monogram thread.") String monogramThreadColour,
            @Size(max = 12) @Pattern(regexp = "^[A-Za-z0-9 .&-]*$", message = "Use letters, numbers, spaces and . & - only.") String monogram,
            /** How many of this garment, all alike. Missing means one. Only shirts and trousers are ordered in numbers. */
            @Min(1) @Max(OrderService.MAX_QUANTITY) Integer quantity,
            @NotNull @Size(max = 60) List<@Valid @NotNull OptionInput> options,
            @NotNull MeasurementMode measurementMode,
            @NotNull LengthUnit measurementUnit,
            @NotNull @Size(max = 40) List<@Valid @NotNull MeasurementInput> measurements,
            /** The customer's height and weight, when given. They decide how much cloth a larger or taller size takes. */
            @DecimalMin("120.0") @DecimalMax("230.0") @Digits(integer = 3, fraction = 1) BigDecimal heightCm,
            @DecimalMin("30.0") @DecimalMax("250.0") @Digits(integer = 3, fraction = 1) BigDecimal weightKg,
            /** The price of this garment as the customer was shown it. It is refused if the shop's price is different. */
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal expectedTotal) {
    }

    /** Moves an order to a step; the optional note is added to its history. */
    public record StatusInput(@NotNull OrderStatus status, @Size(max = 1000) String note) {
    }

    public record NoteInput(@NotBlank @Size(max = 1000) String message) {
    }

    /** Who should work on the order; null means nobody yet. */
    public record AssigneeInput(UUID staffId) {
    }

    // ---------- responses ----------

    public record OptionView(String key, String name, String value, String label, UUID referenceId) {
    }

    public record MeasurementView(String code, String name, BigDecimal valueCm) {
    }

    public record PriceLineView(String label, BigDecimal amount) {
    }

    public record ItemView(UUID id, Garment garment, String title, MeasurementMode measurementMode,
                           LengthUnit measurementUnit, List<OptionView> options,
                           List<MeasurementView> measurements, List<PriceLineView> priceLines,
                           BigDecimal total) {
    }

    public record ContactView(String name, String email, String phone, String line1, String line2, String city,
                              String region, String postalCode, String country) {
    }

    /**
     * The money side of an order: the garments, sales tax, delivery and the total to pay.
     * {@code taxRatePercent} is the rate the tax was worked out at, null when a payment provider worked it out.
     * {@code stripePaymentIntent}, {@code refundable} and {@code cashReceivable} are filled for staff only.
     */
    public record PaymentView(PaymentStatus status, PaymentMethod method, BigDecimal subtotal, BigDecimal tax,
                              BigDecimal shipping, BigDecimal discount, BigDecimal total, Instant paidAt,
                              BigDecimal taxRatePercent,
                              String stripePaymentIntent, boolean refundable, boolean cashReceivable) {
    }

    /** Where to send the customer to pay. */
    public record CheckoutLink(String url) {
    }

    public record StaffRef(UUID id, String name) {
    }

    public record EventView(OrderEventKind kind, String actorName, boolean byStaff, OrderStatus fromStatus,
                            OrderStatus toStatus, String message, Instant at) {
    }

    /** What only staff see about an order: who has it, what they may do next, and its history. */
    public record DeskView(StaffRef assignee, List<OrderStatus> nextStatuses, boolean mayAssignOthers,
                           boolean mayTake, List<EventView> events) {
    }

    /**
     * {@code desk} is filled for staff only; customers never receive it. For a tailor, {@code total},
     * {@code contact} and {@code payment} are null and the items carry no prices (see OrderDeskPolicy).
     */
    public record OrderView(UUID id, String orderNumber, OrderStatus status, String currency, BigDecimal total,
                            Instant placedAt, Instant updatedAt, boolean editable, ContactView contact,
                            String note, PaymentView payment, DeskView desk, List<ItemView> items) {
    }

    /** {@code assigneeName} is filled for staff only. A tailor gets no total, customer or payment. */
    public record OrderSummary(UUID id, String orderNumber, OrderStatus status, String currency, BigDecimal total,
                               Instant placedAt, String title, String customerName, String customerEmail,
                               String assigneeName, PaymentStatus paymentStatus, PaymentMethod paymentMethod) {
    }

    public record OrderPage(List<OrderSummary> items, long total, int page, int size) {
    }

    public record StatusCount(OrderStatus status, long count) {
    }

    /**
     * The numbers on the staff home page. {@code openValue} (the value of orders not yet delivered)
     * is null for anyone who is not an admin.
     */
    public record DashboardView(List<StatusCount> counts, long unassigned, long mine, long placedThisWeek,
                                BigDecimal openValue, List<OrderSummary> waiting, List<OrderSummary> myOrders,
                                List<OrderSummary> recent) {
    }
}
