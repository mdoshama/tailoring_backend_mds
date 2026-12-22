package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.admin.AdminUser;
import com.mdsbespoke.tailor.config.AppProperties;
import com.mdsbespoke.tailor.customer.Customer;
import com.mdsbespoke.tailor.customer.CustomerRepository;
import com.mdsbespoke.tailor.order.OrderDtos.CashOrderInput;
import com.mdsbespoke.tailor.order.OrderDtos.CheckoutLink;
import com.mdsbespoke.tailor.order.OrderDtos.OrderView;
import com.mdsbespoke.tailor.payment.CheckoutSession;
import com.mdsbespoke.tailor.payment.PaymentUnavailableException;
import com.mdsbespoke.tailor.payment.StripeClient;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Taking and returning money for orders.
 * The customer pays on Stripe's own page, so no card detail ever reaches this server. An order becomes
 * "paid" only after this server has asked Stripe itself whether the money was collected: neither the
 * browser coming back from the payment page nor the content of a webhook call is taken on trust.
 */
@Service
@Transactional
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    /** Shown in the order's history as the one who did it. */
    private static final String ACTOR = "Payment";

    private final OrderRepository orders;
    private final OrderService orderService;
    private final StripeClient stripe;
    private final OrderMailer mailer;
    private final AppProperties properties;
    private final CustomerRepository customers;
    private final CheckoutSettings settings;

    public PaymentService(OrderRepository orders, OrderService orderService, StripeClient stripe, OrderMailer mailer,
                          AppProperties properties, CustomerRepository customers, CheckoutSettings settings) {
        this.settings = settings;
        this.customers = customers;
        this.orders = orders;
        this.orderService = orderService;
        this.stripe = stripe;
        this.mailer = mailer;
        this.properties = properties;
    }

    // ---------- customer ----------

    /** Gives the customer the address of the payment page for their unpaid order. */
    public CheckoutLink startCheckout(Customer customer, UUID orderId) {
        CustomerOrder order = orderService.own(customer, orderId);
        if (order.getPaymentStatus() != PaymentStatus.UNPAID || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order does not need paying for.");
        }
        if (!stripe.configured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Online payment is not available yet. Your order is saved; please contact us to pay for it.");
        }
        try {
            // A payment page opened earlier is used again, so one order can never be paid for twice.
            if (order.getStripeSessionId() != null) {
                CheckoutSession earlier = stripe.fetchCheckout(order.getStripeSessionId());
                if (earlier.paid()) {
                    // Already paid on that page: record it and take the customer to their order instead.
                    applyPaid(order, earlier);
                    return new CheckoutLink(properties.siteUrl() + "/account/orders/" + order.getId() + "?paid=1");
                }
                if (earlier.open() && earlier.url() != null
                        && earlier.amountSubtotal() == PaymentAmounts.toCents(order.getSubtotal())) {
                    return new CheckoutLink(earlier.url());
                }
            }
            String page = properties.siteUrl() + "/account/orders/" + order.getId();
            String title = order.getItems().isEmpty() ? "Bespoke order"
                    : OrderMapper.title(order.getItems().stream().map(OrderItem::getTitle).toList());
            CheckoutSession session = stripe.createCheckout(new StripeClient.CheckoutRequest(
                    order.getId().toString(), order.getOrderNumber(), title,
                    PaymentAmounts.toCents(order.getSubtotal()), order.getCurrency().toLowerCase(),
                    order.getContactEmail(), page + "?paid=1", page + "?payment=cancelled"));
            if (session.id() == null || session.url() == null) {
                throw new PaymentUnavailableException("Stripe did not return a payment page.");
            }
            order.setStripeSessionId(session.id());
            return new CheckoutLink(session.url());
        } catch (PaymentUnavailableException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "We could not open the payment page just now. Your order is saved. Please try again in a moment.");
        }
    }

    /**
     * Finishes checkout without a card: the customer will pay in cash when the garment is delivered.
     * They give their name, phone and delivery address here, and the whole bag goes to the tailor as one order, unpaid.
     */
    public OrderView placeWithCash(Customer customer, UUID orderId, CashOrderInput in) {
        if (!properties.cashAllowed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Paying with cash is not available. Please pay by card.");
        }
        CustomerOrder order = orderService.own(customer, orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || order.getPaymentStatus() != PaymentStatus.UNPAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order has already been placed.");
        }
        // Checked before anything changes: something in the bag, the total the customer saw, and cloth on the shelf.
        orderService.prepareToPlace(order, in.expectedTotal());
        OrderService.setContact(order, in.contact());
        order.setCustomerNote(OrderService.clean(in.note()));
        order.setPaymentMethod(PaymentMethod.CASH);
        order.setStatus(OrderStatus.SUBMITTED);
        orders.saveAndFlush(order);
        orderService.addEvent(order, OrderEventKind.PAYMENT, null, order.getContactName(), OrderStatus.PENDING_PAYMENT,
                OrderStatus.SUBMITTED, "Order placed. To be paid in cash on delivery: " + amount(order) + ".");
        // A first order fills in the customer's profile, so they do not type their details twice.
        customers.findById(customer.getId()).ifPresent(profile -> {
            if (profile.getFullName() == null || profile.getFullName().isBlank()) {
                profile.setFullName(order.getContactName());
            }
            if (profile.getPhone() == null || profile.getPhone().isBlank()) {
                profile.setPhone(order.getContactPhone());
            }
        });
        sendEmails(order);
        return OrderMapper.view(order, null);
    }

    /**
     * Called when the customer comes back from the payment page: asks Stripe whether the order was paid,
     * so the page is right even if Stripe's own notification has not arrived yet.
     */
    public OrderView refresh(Customer customer, UUID orderId) {
        CustomerOrder order = orderService.own(customer, orderId);
        if (order.getPaymentStatus() == PaymentStatus.UNPAID && order.getStripeSessionId() != null && stripe.configured()) {
            try {
                CheckoutSession session = stripe.fetchCheckout(order.getStripeSessionId());
                if (session.paid()) {
                    applyPaid(order, session);
                }
            } catch (PaymentUnavailableException e) {
                // The order page still shows; the notification from Stripe will settle it.
                log.warn("Could not check payment for order {}", order.getOrderNumber());
            }
        }
        return OrderMapper.view(order, null);
    }

    // ---------- notifications from Stripe (see StripeWebhookController) ----------

    /** A payment page was completed. Stripe is asked again for the session, so nothing in the call itself is trusted. */
    public void confirmSession(String sessionId) {
        CheckoutSession session = stripe.fetchCheckout(sessionId);
        Optional<CustomerOrder> order = find(session);
        if (order.isEmpty()) {
            log.warn("Stripe session {} does not belong to any order here", sessionId);
            return;
        }
        if (session.paid()) {
            applyPaid(order.get(), session);
        }
    }

    /** A pay-later or bank payment that did not go through after the page was completed. */
    public void noteFailure(String sessionId) {
        orders.findByStripeSessionId(sessionId).ifPresent(order -> orderService.addEvent(order, OrderEventKind.PAYMENT,
                null, ACTOR, null, null, "The payment did not go through. The customer can try again."));
    }

    /** The whole payment was returned, here or directly in Stripe. */
    public void markRefunded(String paymentIntent) {
        orders.findByStripePaymentIntent(paymentIntent)
                .filter(order -> order.getPaymentStatus() == PaymentStatus.PAID)
                .ifPresent(order -> {
                    order.setPaymentStatus(PaymentStatus.REFUNDED);
                    orderService.addEvent(order, OrderEventKind.PAYMENT, null, ACTOR, null, null,
                            "Refunded in full: " + order.getCurrency() + " " + order.getTotal().toPlainString() + ".");
                });
    }

    // ---------- staff ----------

    /** Returns the whole payment to the customer. Admins only. The order's step is left for the admin to decide. */
    public OrderView refund(AdminUser actor, UUID orderId) {
        if (!OrderDeskPolicy.mayRefund(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an admin can refund a payment. Please ask one.");
        }
        CustomerOrder order = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        if (order.getPaymentStatus() != PaymentStatus.PAID || order.getStripePaymentIntent() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is no payment on this order to refund.");
        }
        try {
            stripe.refundInFull(order.getStripePaymentIntent(), "refund-" + order.getId());
        } catch (PaymentUnavailableException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The refund could not be made just now. Nothing has changed. Please try again, or refund it in Stripe.");
        }
        order.setPaymentStatus(PaymentStatus.REFUNDED);
        orderService.addEvent(order, OrderEventKind.PAYMENT, actor.getId(), actor.getDisplayName(), null, null,
                "Refunded in full: " + order.getCurrency() + " " + order.getTotal().toPlainString() + ".");
        return orderService.staffView(actor, order);
    }

    /** Records that the customer has handed over the cash for a cash order. Admins only. */
    public OrderView markCashReceived(AdminUser actor, UUID orderId) {
        if (!OrderDeskPolicy.mayRefund(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an admin can record a payment. Please ask one.");
        }
        CustomerOrder order = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        if (order.getPaymentMethod() != PaymentMethod.CASH || order.getPaymentStatus() != PaymentStatus.UNPAID
                || order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is no cash to record for this order.");
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(Instant.now());
        orderService.addEvent(order, OrderEventKind.PAYMENT, actor.getId(), actor.getDisplayName(), null, null,
                "Cash received: " + amount(order) + ".");
        return orderService.staffView(actor, order);
    }

    // ---------- shared ----------

    private static String amount(CustomerOrder order) {
        return order.getCurrency() + " " + order.getTotal().toPlainString();
    }


    private Optional<CustomerOrder> find(CheckoutSession session) {
        Optional<CustomerOrder> bySession = orders.findByStripeSessionId(session.id());
        if (bySession.isPresent() || session.orderId() == null) {
            return bySession;
        }
        try {
            return orders.findById(UUID.fromString(session.orderId()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Records a collected payment: what was charged, where to deliver, and the order moves to the tailor.
     * Safe to call more than once for the same payment (Stripe may notify twice, and the customer's
     * browser may ask at the same moment): only the first call changes anything.
     */
    private void applyPaid(CustomerOrder order, CheckoutSession session) {
        if (order.getPaymentStatus() != PaymentStatus.UNPAID) {
            return;
        }
        if (session.orderId() != null && !session.orderId().equals(order.getId().toString())) {
            log.error("Stripe session {} names order {} but was matched to {}; ignored", session.id(), session.orderId(), order.getId());
            return;
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaymentMethod(PaymentMethod.CARD);
        order.setPaidAt(Instant.now());
        order.setStripeSessionId(session.id());
        order.setStripePaymentIntent(session.paymentIntent());
        // The payment provider worked the tax out from the delivery address: the shop's own rate does not apply.
        order.setTaxRatePercent(null);
        order.setTaxAmount(PaymentAmounts.fromCents(session.amountTax()));
        order.setShippingAmount(PaymentAmounts.fromCents(session.amountShipping()));
        order.setDiscountAmount(PaymentAmounts.fromCents(session.amountDiscount()));
        order.setTotal(PaymentAmounts.fromCents(session.amountTotal()));
        if (session.name() != null) {
            order.setContactName(OrderService.clean(limit(session.name(), 120)));
        }
        if (session.phone() != null) {
            order.setContactPhone(limit(session.phone(), 32));
        }
        CheckoutSession.Address to = session.address();
        if (to != null) {
            order.setShipLine1(limit(to.line1(), 120));
            order.setShipLine2(limit(to.line2(), 120));
            order.setShipCity(limit(to.city(), 80));
            order.setShipRegion(limit(to.region(), 80));
            order.setShipPostalCode(limit(to.postalCode(), 16));
            order.setShipCountry(limit(to.country(), 2));
        }
        OrderStatus from = order.getStatus();
        if (from == OrderStatus.PENDING_PAYMENT) {
            order.setStatus(OrderStatus.SUBMITTED);
        }
        orders.saveAndFlush(order);
        orderService.addEvent(order, OrderEventKind.PAYMENT, null, ACTOR, from, order.getStatus(),
                "Paid " + order.getCurrency() + " " + order.getTotal().toPlainString() + " through Stripe.");
        if (session.amountSubtotal() != PaymentAmounts.toCents(order.getSubtotal())) {
            // Should never happen: the page is opened for the order's own subtotal. Flag it for a person to look at.
            orderService.addEvent(order, OrderEventKind.NOTE, null, ACTOR, null, null,
                    "Check this payment in Stripe: the amount paid for does not match the order's subtotal.");
        }
        sendEmails(order);
    }

    /**
     * Tells the customer their order is placed, and the shop that there is a new one (when it has given an address
     * in Admin). A failed email never undoes an order: it is logged and the order stands.
     */
    private void sendEmails(CustomerOrder order) {
        OrderEmailText.Summary summary = summary(order);
        try {
            mailer.send(order.getContactEmail(), OrderEmailText.customerSubject(summary),
                    OrderEmailText.forCustomer(summary, properties.siteUrl() + "/account/orders/" + order.getId()));
        } catch (RuntimeException e) {
            log.warn("Order confirmation email for {} was not sent: {}", order.getOrderNumber(), e.getMessage());
        }
        String shop = settings.current().getOrderEmail();
        if (shop == null || shop.isBlank()) {
            return;
        }
        try {
            mailer.send(shop, OrderEmailText.shopSubject(summary),
                    OrderEmailText.forShop(summary, properties.siteUrl() + "/admin/orders/" + order.getId()));
        } catch (RuntimeException e) {
            log.warn("New-order email to the shop for {} was not sent: {}", order.getOrderNumber(), e.getMessage());
        }
    }

    private static OrderEmailText.Summary summary(CustomerOrder o) {
        return new OrderEmailText.Summary(o.getOrderNumber(), o.getContactName(), o.getContactEmail(), o.getContactPhone(),
                o.getShipLine1() == null ? "To be arranged" : OrderService.address(o), o.getCustomerNote(),
                o.getItems().stream().map(i -> new OrderEmailText.Garment(i.getTitle(),
                        i.getPriceLines().stream().map(l -> new GarmentPricing.Line(l.getLabel(), l.getAmount())).toList(),
                        i.getTotal())).toList(),
                o.getSubtotal(), o.getTaxAmount(), o.getTaxRatePercent(), o.getShippingAmount(), o.getTotal(),
                o.getPaymentStatus() == PaymentStatus.PAID);
    }

    private static String limit(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }
}
