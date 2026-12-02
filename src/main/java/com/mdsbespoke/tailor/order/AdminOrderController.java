package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.admin.AdminUser;
import com.mdsbespoke.tailor.admin.CurrentStaff;
import com.mdsbespoke.tailor.order.OrderDtos.AssigneeInput;
import com.mdsbespoke.tailor.order.OrderDtos.DashboardView;
import com.mdsbespoke.tailor.order.OrderDtos.NoteInput;
import com.mdsbespoke.tailor.order.OrderDtos.OrderPage;
import com.mdsbespoke.tailor.order.OrderDtos.OrderView;
import com.mdsbespoke.tailor.order.OrderDtos.StaffRef;
import com.mdsbespoke.tailor.order.OrderDtos.StatusInput;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The staff order desk, open to admins and tailors (see SecurityConfig). Every change is made in the
 * name of the signed-in staff member, checked against {@link OrderDeskPolicy} and written to the order's history.
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminOrderController {

    private final OrderService service;
    private final PaymentService payments;
    private final CurrentStaff current;

    public AdminOrderController(OrderService service, PaymentService payments, CurrentStaff current) {
        this.service = service;
        this.payments = payments;
        this.current = current;
    }

    @GetMapping("/dashboard")
    DashboardView dashboard(Authentication authentication) {
        return service.dashboard(current.require(authentication));
    }

    /** {@code assigned} is "me", "none" or left out for everyone's orders. */
    @GetMapping("/orders")
    OrderPage list(@RequestParam(required = false) OrderStatus status,
                   @RequestParam(required = false) String assigned,
                   @RequestParam(required = false) String q,
                   @RequestParam(defaultValue = "0") int page,
                   @RequestParam(defaultValue = "25") int size,
                   Authentication authentication) {
        AdminUser actor = current.require(authentication);
        return service.search(actor, status, "me".equals(assigned) ? actor.getId() : null, "none".equals(assigned), q, page, size);
    }

    /** Declared before "/orders/{id}" would be tried: the people an order can be given to. */
    @GetMapping("/orders/assignees")
    List<StaffRef> assignees() {
        return service.assignees();
    }

    @GetMapping("/orders/{id}")
    OrderView get(@PathVariable UUID id, Authentication authentication) {
        return service.getForStaff(current.require(authentication), id);
    }

    @PutMapping("/orders/{id}/status")
    OrderView setStatus(@PathVariable UUID id, @Valid @RequestBody StatusInput in, Authentication authentication) {
        return service.setStatus(current.require(authentication), id, in);
    }

    @PostMapping("/orders/{id}/notes")
    OrderView addNote(@PathVariable UUID id, @Valid @RequestBody NoteInput in, Authentication authentication) {
        return service.addNote(current.require(authentication), id, in);
    }

    /** Returns the whole payment to the customer. Admins only (checked in PaymentService). */
    @PostMapping("/orders/{id}/refund")
    OrderView refund(@PathVariable UUID id, Authentication authentication) {
        return payments.refund(current.require(authentication), id);
    }

    /** Records that cash was handed over for a cash order. Admins only (checked in PaymentService). */
    @PostMapping("/orders/{id}/cash-received")
    OrderView cashReceived(@PathVariable UUID id, Authentication authentication) {
        return payments.markCashReceived(current.require(authentication), id);
    }

    @PutMapping("/orders/{id}/assignee")
    OrderView assign(@PathVariable UUID id, @Valid @RequestBody AssigneeInput in, Authentication authentication) {
        return service.assign(current.require(authentication), id, in);
    }
}
