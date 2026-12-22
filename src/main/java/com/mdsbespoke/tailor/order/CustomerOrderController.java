package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.customer.CurrentCustomer;
import com.mdsbespoke.tailor.order.OrderDtos.CashOrderInput;
import com.mdsbespoke.tailor.order.OrderDtos.CheckoutLink;
import com.mdsbespoke.tailor.order.OrderDtos.ContactInput;
import com.mdsbespoke.tailor.order.OrderDtos.OrderInput;
import com.mdsbespoke.tailor.order.OrderDtos.OrderSummary;
import com.mdsbespoke.tailor.order.OrderDtos.OrderView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The signed-in customer's own orders. Needs the CUSTOMER role (see SecurityConfig); every call
 * starts from the session's customer, so one customer can never see or change another's order.
 */
@RestController
@RequestMapping("/api/v1/me/orders")
public class CustomerOrderController {

    private final OrderService service;
    private final PaymentService payments;
    private final CurrentCustomer current;

    public CustomerOrderController(OrderService service, PaymentService payments, CurrentCustomer current) {
        this.service = service;
        this.payments = payments;
        this.current = current;
    }

    @GetMapping
    List<OrderSummary> list(Authentication authentication) {
        return service.listOwn(current.require(authentication));
    }

    @GetMapping("/{id}")
    OrderView get(@PathVariable UUID id, Authentication authentication) {
        return service.getOwn(current.require(authentication), id);
    }

    /** The customer's bag: 200 with the order, or 204 when the bag is empty. */
    @GetMapping("/bag")
    ResponseEntity<OrderView> bag(Authentication authentication) {
        return service.bag(current.require(authentication)).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/bag/items")
    @ResponseStatus(HttpStatus.CREATED)
    OrderView addToBag(@Valid @RequestBody OrderInput in, Authentication authentication) {
        return service.addToBag(current.require(authentication), in);
    }

    @PutMapping("/{id}/items/{itemId}")
    OrderView changeItem(@PathVariable UUID id, @PathVariable UUID itemId, @Valid @RequestBody OrderInput in, Authentication authentication) {
        return service.changeItem(current.require(authentication), id, itemId, in);
    }

    /** 200 with what is left of the order, or 204 when the bag's last garment was removed and the bag is gone. */
    @DeleteMapping("/{id}/items/{itemId}")
    ResponseEntity<OrderView> removeItem(@PathVariable UUID id, @PathVariable UUID itemId, Authentication authentication) {
        return service.removeItem(current.require(authentication), id, itemId).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** New delivery details for a placed order, until the tailor confirms it. */
    @PutMapping("/{id}/contact")
    OrderView changeContact(@PathVariable UUID id, @Valid @RequestBody ContactInput in, Authentication authentication) {
        return service.changeContact(current.require(authentication), id, in);
    }

    /** Opens (or reopens) the payment page for an unpaid order and returns its address. */
    @PostMapping("/{id}/checkout")
    CheckoutLink checkout(@PathVariable UUID id, Authentication authentication) {
        return payments.startCheckout(current.require(authentication), id);
    }

    /** Finishes checkout with cash on delivery: takes the delivery details and sends the order to the tailor. */
    @PostMapping("/{id}/place-cash")
    OrderView placeWithCash(@PathVariable UUID id, @Valid @RequestBody CashOrderInput in, Authentication authentication) {
        return payments.placeWithCash(current.require(authentication), id, in);
    }

    /** Asks Stripe whether the order has been paid; used when the customer returns from the payment page. */
    @PostMapping("/{id}/payment/refresh")
    OrderView refreshPayment(@PathVariable UUID id, Authentication authentication) {
        return payments.refresh(current.require(authentication), id);
    }

    @PostMapping("/{id}/cancel")
    OrderView cancel(@PathVariable UUID id, Authentication authentication) {
        return service.cancel(current.require(authentication), id);
    }
}
