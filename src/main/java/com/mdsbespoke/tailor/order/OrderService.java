package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.admin.AdminUser;
import com.mdsbespoke.tailor.admin.AdminUserRepository;
import com.mdsbespoke.tailor.admin.StaffRole;
import com.mdsbespoke.tailor.catalogue.ButtonStyle;
import com.mdsbespoke.tailor.catalogue.ButtonUse;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.ButtonRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.FabricRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.LiningRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.MakingPriceRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.MeasurementRepository;
import com.mdsbespoke.tailor.catalogue.ClothUse;
import com.mdsbespoke.tailor.catalogue.Construction;
import com.mdsbespoke.tailor.catalogue.Fabric;
import com.mdsbespoke.tailor.catalogue.Garment;
import com.mdsbespoke.tailor.catalogue.Lining;
import com.mdsbespoke.tailor.catalogue.MakingPrice;
import com.mdsbespoke.tailor.catalogue.StockService;
import com.mdsbespoke.tailor.customer.Customer;
import com.mdsbespoke.tailor.order.OrderDtos.AssigneeInput;
import com.mdsbespoke.tailor.order.OrderDtos.DashboardView;
import com.mdsbespoke.tailor.order.OrderDtos.DeskView;
import com.mdsbespoke.tailor.order.OrderDtos.EventView;
import com.mdsbespoke.tailor.order.OrderDtos.MeasurementInput;
import com.mdsbespoke.tailor.order.OrderDtos.NoteInput;
import com.mdsbespoke.tailor.order.OrderDtos.OptionInput;
import com.mdsbespoke.tailor.order.OrderDtos.OrderInput;
import com.mdsbespoke.tailor.order.OrderDtos.OrderPage;
import com.mdsbespoke.tailor.order.OrderDtos.OrderSummary;
import com.mdsbespoke.tailor.order.OrderDtos.OrderView;
import com.mdsbespoke.tailor.order.OrderDtos.StaffRef;
import com.mdsbespoke.tailor.order.OrderDtos.StatusCount;
import com.mdsbespoke.tailor.order.OrderDtos.StatusInput;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Places, changes and tracks orders.
 * The browser sends ids and choices only. Names and prices are read from the catalogue here, the bill
 * is worked out here, and everything is copied into the order so later catalogue changes never touch it.
 */
@Service
@Transactional
public class OrderService {

    static final String CURRENCY = "USD";
    /** Orders a customer may have waiting for the tailor at once; stops a script filling the queue. */
    static final int MAX_OPEN_ORDERS = 10;
    /** Garments that can be ordered online today: every garment now has a designer. A new garment is added here once its designer exists. */
    private static final Set<Garment> ORDERABLE = EnumSet.allOf(Garment.class);
    /** The most shirts, or pairs of trousers, of one design in an order. */
    static final int MAX_QUANTITY = 20;
    /** A shirt monogram is initials: it has to fit on a cuff. */
    static final int SHIRT_MONOGRAM_MAX = 5;
    /** Keys the server fills in itself from the catalogue; the browser's copies are ignored. */
    private static final Set<String> STOCK_KEYS =
            Set.of("fabric", "lining", "buttons", "piping", "thread", "monoThread", "construction", "monogram", "quantity");

    /** An order the customer has started or paid for that the workshop has not confirmed yet. */
    private static final Set<OrderStatus> WAITING = EnumSet.of(OrderStatus.PENDING_PAYMENT, OrderStatus.SUBMITTED);
    /** Steps where there is still work to do. */
    private static final Set<OrderStatus> OPEN =
            EnumSet.of(OrderStatus.SUBMITTED, OrderStatus.CONFIRMED, OrderStatus.IN_PRODUCTION, OrderStatus.READY);
    static final int MAX_PAGE_SIZE = 100;

    private final OrderRepository orders;
    private final OrderEventRepository events;
    private final AdminUserRepository staff;
    private final FabricRepository fabrics;
    private final LiningRepository linings;
    private final ButtonRepository buttons;
    private final StockService stock;
    private final MakingPriceRepository making;
    private final MeasurementRepository measurementGuides;

    public OrderService(OrderRepository orders, OrderEventRepository events, AdminUserRepository staff,
                        FabricRepository fabrics, LiningRepository linings,
                        ButtonRepository buttons, StockService stock, MakingPriceRepository making,
                        MeasurementRepository measurementGuides) {
        this.orders = orders;
        this.events = events;
        this.staff = staff;
        this.fabrics = fabrics;
        this.linings = linings;
        this.buttons = buttons;
        this.stock = stock;
        this.making = making;
        this.measurementGuides = measurementGuides;
    }

    // ---------- customer ----------

    public OrderView place(Customer customer, OrderInput in) {
        if (orders.countByCustomerIdAndStatusIn(customer.getId(), WAITING) >= MAX_OPEN_ORDERS) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "You already have several orders waiting. Please pay for or cancel one of them first.");
        }
        CustomerOrder order = new CustomerOrder("MDS-" + orders.nextOrderNumber(), customer.getId(), CURRENCY);
        fill(order, customer, in);
        CustomerOrder saved = orders.saveAndFlush(order);
        addEvent(saved, OrderEventKind.PLACED, null, saved.getContactName(), null, OrderStatus.PENDING_PAYMENT, null);
        return OrderMapper.view(saved, null);
    }

    /** Until money has been taken or the tailor has confirmed it, the customer can change everything about their order. */
    public OrderView change(Customer customer, UUID id, OrderInput in) {
        CustomerOrder order = own(customer, id);
        requireOpen(order);
        order.getItems().clear();
        // Remove the old garment rows before the new ones are written.
        orders.flush();
        fill(order, customer, in);
        CustomerOrder saved = orders.saveAndFlush(order);
        addEvent(saved, OrderEventKind.CUSTOMER_CHANGED, null, saved.getContactName(), null, null, null);
        return OrderMapper.view(saved, null);
    }

    public OrderView cancel(Customer customer, UUID id) {
        CustomerOrder order = own(customer, id);
        requireOpen(order);
        OrderStatus from = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        addEvent(order, OrderEventKind.STATUS, null, order.getContactName(), from, OrderStatus.CANCELLED,
                "Cancelled by the customer.");
        return OrderMapper.view(order, null);
    }

    @Transactional(readOnly = true)
    public List<OrderSummary> listOwn(Customer customer) {
        return orders.findAllByCustomerIdOrderByPlacedAtDesc(customer.getId()).stream()
                .map(o -> OrderMapper.summary(o, Map.of())).toList();
    }

    @Transactional(readOnly = true)
    public OrderView getOwn(Customer customer, UUID id) {
        return OrderMapper.view(own(customer, id), null);
    }

    // ---------- staff: the order desk ----------

    /**
     * Orders for the desk, newest first. Every filter is optional: a step, the orders given to one
     * staff member, only orders nobody has yet, and a search over order number, customer name and email.
     * A tailor searches by order number only (otherwise a search could be used to find out who a customer is)
     * and is not shown designs that have not been placed.
     */
    @Transactional(readOnly = true)
    public OrderPage search(AdminUser actor, OrderStatus status, UUID assignee, boolean unassigned, String query, int page, int size) {
        String q = cleanQuery(query);
        boolean full = OrderDeskPolicy.seesCustomer(actor.getRole());
        Specification<CustomerOrder> spec = (root, criteria, cb) -> {
            List<Predicate> all = new ArrayList<>();
            if (!OrderDeskPolicy.seesOrderAt(actor.getRole(), OrderStatus.PENDING_PAYMENT)) {
                all.add(cb.notEqual(root.get("status"), OrderStatus.PENDING_PAYMENT));
            }
            if (status != null) {
                all.add(cb.equal(root.get("status"), status));
            }
            if (unassigned) {
                all.add(cb.isNull(root.get("assignedTo")));
            } else if (assignee != null) {
                all.add(cb.equal(root.get("assignedTo"), assignee));
            }
            if (q != null) {
                String like = "%" + q + "%";
                all.add(full
                        ? cb.or(cb.like(cb.lower(root.<String>get("orderNumber")), like),
                                cb.like(cb.lower(root.<String>get("contactName")), like),
                                cb.like(cb.lower(root.<String>get("contactEmail")), like))
                        : cb.like(cb.lower(root.<String>get("orderNumber")), like));
            }
            return cb.and(all.toArray(new Predicate[0]));
        };
        int safeSize = Math.max(1, Math.min(MAX_PAGE_SIZE, size));
        Page<CustomerOrder> found = orders.findAll(spec,
                PageRequest.of(Math.max(0, page), safeSize, Sort.by(Sort.Direction.DESC, "placedAt")));
        Map<UUID, String> names = staffNames();
        return new OrderPage(found.getContent().stream().map(o -> summaryFor(actor, o, names)).toList(),
                found.getTotalElements(), found.getNumber(), found.getSize());
    }

    @Transactional(readOnly = true)
    public OrderView getForStaff(AdminUser actor, UUID id) {
        return staffView(actor, forStaff(actor, id));
    }

    /** The order, if this staff member may see it. One they may not see looks the same as one that does not exist. */
    private CustomerOrder forStaff(AdminUser actor, UUID id) {
        return orders.findById(id)
                .filter(o -> OrderDeskPolicy.seesOrderAt(actor.getRole(), o.getStatus()))
                .orElseThrow(OrderService::notFound);
    }

    private static OrderSummary summaryFor(AdminUser actor, CustomerOrder o, Map<UUID, String> names) {
        return OrderDeskPolicy.seesCustomer(actor.getRole()) ? OrderMapper.summary(o, names) : OrderMapper.workshopSummary(o, names);
    }

    /** Moves an order to its next step. What each role may do is decided by {@link OrderDeskPolicy}. */
    public OrderView setStatus(AdminUser actor, UUID id, StatusInput in) {
        CustomerOrder order = forStaff(actor, id);
        OrderStatus from = order.getStatus();
        if (in.status() == from) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order is already at that step. Reload to see the latest.");
        }
        if (!from.next().contains(in.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order cannot be moved to that step from where it is now.");
        }
        if (!OrderDeskPolicy.nextSteps(actor.getRole(), from).contains(in.status())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an admin can do that. Please ask one.");
        }
        order.setStatus(in.status());
        CustomerOrder saved = orders.saveAndFlush(order);
        addEvent(saved, OrderEventKind.STATUS, actor.getId(), actor.getDisplayName(), from, in.status(), clean(in.note()));
        return staffView(actor, saved);
    }

    public OrderView addNote(AdminUser actor, UUID id, NoteInput in) {
        CustomerOrder order = forStaff(actor, id);
        String message = clean(in.message());
        if (message == null) {
            throw unprocessable("Write a note first.");
        }
        addEvent(order, OrderEventKind.NOTE, actor.getId(), actor.getDisplayName(), null, null, message);
        return staffView(actor, order);
    }

    /** Sets who works on the order. Admins choose anyone; a tailor can only take an order nobody has. */
    public OrderView assign(AdminUser actor, UUID id, AssigneeInput in) {
        CustomerOrder order = forStaff(actor, id);
        UUID target = in.staffId();
        if (!OrderDeskPolicy.mayAssign(actor.getRole(), actor.getId(), order.getAssignedTo(), target)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    order.getAssignedTo() == null ? "Only an admin can give an order to someone else."
                            : "This order already belongs to someone. Ask an admin to move it.");
        }
        String message = "Nobody is assigned now.";
        if (target != null) {
            AdminUser to = staff.findById(target).filter(AdminUser::isEnabled)
                    .orElseThrow(() -> unprocessable("Choose someone on the team whose account is switched on."));
            message = target.equals(actor.getId()) ? "Took this order." : "Given to " + to.getDisplayName() + ".";
        }
        if (!Objects.equals(order.getAssignedTo(), target)) {
            order.setAssignedTo(target);
            orders.saveAndFlush(order);
            addEvent(order, OrderEventKind.ASSIGNED, actor.getId(), actor.getDisplayName(), null, null, message);
        }
        return staffView(actor, order);
    }

    /** The staff an order can be given to: everyone whose account is switched on. */
    @Transactional(readOnly = true)
    public List<StaffRef> assignees() {
        return staff.findAllByEnabledTrueOrderByDisplayNameAsc().stream()
                .map(u -> new StaffRef(u.getId(), u.getDisplayName())).toList();
    }

    /** The staff home page: how many orders are at each step, what is waiting, and this person's own work. */
    @Transactional(readOnly = true)
    public DashboardView dashboard(AdminUser actor) {
        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (Object[] row : orders.countByStatus()) {
            byStatus.put((OrderStatus) row[0], ((Number) row[1]).longValue());
        }
        List<StatusCount> counts = new ArrayList<>();
        for (OrderStatus status : OrderStatus.values()) {
            if (OrderDeskPolicy.seesOrderAt(actor.getRole(), status)) {
                counts.add(new StatusCount(status, byStatus.getOrDefault(status, 0L)));
            }
        }
        Map<UUID, String> names = staffNames();
        boolean all = OrderDeskPolicy.seesOrderAt(actor.getRole(), OrderStatus.PENDING_PAYMENT);
        return new DashboardView(
                counts,
                orders.countByAssignedToIsNullAndStatusIn(OPEN),
                orders.countByAssignedToAndStatusIn(actor.getId(), OPEN),
                all ? orders.countByPlacedAtAfter(Instant.now().minus(Duration.ofDays(7)))
                        : orders.countByPlacedAtAfterAndStatusNot(Instant.now().minus(Duration.ofDays(7)), OrderStatus.PENDING_PAYMENT),
                OrderDeskPolicy.seesTotals(actor.getRole()) ? orders.sumTotal(OPEN) : null,
                orders.findTop5ByStatusOrderByPlacedAtAsc(OrderStatus.SUBMITTED).stream().map(o -> summaryFor(actor, o, names)).toList(),
                orders.findTop5ByAssignedToAndStatusInOrderByPlacedAtAsc(actor.getId(), OPEN).stream().map(o -> summaryFor(actor, o, names)).toList(),
                (all ? orders.findTop5ByOrderByPlacedAtDesc() : orders.findTop5ByStatusNotOrderByPlacedAtDesc(OrderStatus.PENDING_PAYMENT))
                        .stream().map(o -> summaryFor(actor, o, names)).toList());
    }

    // Public because PaymentService calls it through Spring's transaction proxy.
    public OrderView staffView(AdminUser actor, CustomerOrder order) {
        UUID assignedTo = order.getAssignedTo();
        StaffRef assignee = assignedTo == null ? null
                : new StaffRef(assignedTo, staff.findById(assignedTo).map(AdminUser::getDisplayName).orElse("Former staff member"));
        StaffRole role = actor.getRole();
        boolean named = OrderDeskPolicy.seesCustomer(role);
        // A customer's own lines carry their name; a tailor sees "Customer" instead.
        List<EventView> history = events.findAllByOrderIdOrderByCreatedAtAscIdAsc(order.getId()).stream()
                .filter(e -> OrderDeskPolicy.seesEvent(role, e.getKind(), e.getActorId() != null))
                .map(e -> new EventView(e.getKind(), named || e.getActorId() != null ? e.getActorName() : "Customer",
                        e.getActorId() != null, e.getFromStatus(), e.getToStatus(), e.getMessage(), e.getCreatedAt()))
                .toList();
        boolean open = OPEN.contains(order.getStatus());
        DeskView desk = new DeskView(assignee,
                List.copyOf(OrderDeskPolicy.nextSteps(actor.getRole(), order.getStatus())),
                open && OrderDeskPolicy.mayAssign(actor.getRole(), actor.getId(), assignedTo, null),
                open && OrderDeskPolicy.mayAssign(actor.getRole(), actor.getId(), assignedTo, actor.getId())
                        && !actor.getId().equals(assignedTo),
                history);
        return named && OrderDeskPolicy.seesMoney(role)
                ? OrderMapper.view(order, desk, OrderDeskPolicy.mayRefund(role))
                : OrderMapper.workshopView(order, desk);
    }

    private Map<UUID, String> staffNames() {
        return staff.findAll().stream().collect(Collectors.toMap(AdminUser::getId, AdminUser::getDisplayName));
    }

    public void addEvent(CustomerOrder order, OrderEventKind kind, UUID actorId, String actorName, OrderStatus from,
                        OrderStatus to, String message) {
        events.save(new OrderEvent(order.getId(), kind, actorId, actorName, from, to, message));
    }

    /** Search text is lower-cased and stripped of everything but letters, digits and a few safe marks. */
    static String cleanQuery(String query) {
        if (query == null) {
            return null;
        }
        String cleaned = query.toLowerCase().replaceAll("[^\\p{L}\\p{N} @.+-]", " ").trim();
        if (cleaned.length() > 60) {
            cleaned = cleaned.substring(0, 60);
        }
        return cleaned.isEmpty() ? null : cleaned;
    }

    // ---------- building an order ----------

    private void fill(CustomerOrder order, Customer customer, OrderInput in) {
        // The delivery address and phone are given at the end of checkout; until then the account's details
        // stand in. An order being changed keeps the details the customer already gave for it.
        if (order.getContactName() == null) {
            String name = clean(customer.getFullName());
            order.setContactName(name != null ? name : customer.getEmail());
            order.setContactPhone(clean(customer.getPhone()));
        }
        order.setContactEmail(customer.getEmail());
        order.setCustomerNote(clean(in.note()));

        OrderItem item = buildItem(order, in);
        order.getItems().add(item);
        order.setSubtotal(item.getTotal());
        order.setTotal(item.getTotal());
    }

    private OrderItem buildItem(CustomerOrder order, OrderInput in) {
        if (!ORDERABLE.contains(in.garment())) {
            throw unprocessable("Online ordering for this garment is not open yet. Please book a fitting.");
        }
        Garment garment = in.garment();
        // A shirt has no canvas, lining or piping, takes shirtings and shirt buttons, and can be ordered in numbers.
        boolean shirt = garment == Garment.SHIRT;
        // Trousers are the same, except that they are cut from suitings and take suit buttons, and have no monogram.
        boolean trouser = garment == Garment.TROUSER;
        // A waistcoat has no canvas, piping or monogram either, but its back and inside are cut from a lining.
        boolean waistcoat = garment == Garment.WAISTCOAT;
        // None of the three has a construction to choose: each has one making price.
        // A suit or a three-piece suit is ordered like a jacket: by construction, with a lining, piping and a monogram.
        boolean standard = shirt || trouser || waistcoat;
        Construction construction = standard ? Construction.STANDARD : in.construction();
        if (!standard && construction == Construction.STANDARD) {
            throw unprocessable("Please choose a construction.");
        }
        MakingPrice rule = making.findByGarmentAndConstructionAndActiveTrue(garment, construction)
                .orElseThrow(() -> unprocessable(shirt
                        ? "Shirts cannot be ordered online at the moment. Please book a fitting."
                        : trouser
                                ? "Trousers cannot be ordered online at the moment. Please book a fitting."
                                : waistcoat
                                        ? "Waistcoats cannot be ordered online at the moment. Please book a fitting."
                                        : "That construction cannot be ordered online at the moment. Please choose another."));
        ClothUse clothUse = shirt ? ClothUse.SHIRTING : ClothUse.SUITING;
        Fabric fabric = fabrics.findById(in.fabricId())
                .filter(f -> f.isActive() && f.getBrand().isActive() && f.getUse() == clothUse)
                .orElseThrow(() -> unprocessable("The cloth you chose is no longer available. Please choose another."));
        Lining lining = shirt || trouser || in.liningId() == null ? null : linings.findById(in.liningId())
                .filter(Lining::isActive)
                .orElseThrow(() -> unprocessable("The lining you chose is no longer available. Please choose another."));
        ButtonUse buttonUse = shirt ? ButtonUse.SHIRT : ButtonUse.SUIT;
        ButtonStyle button = in.buttonId() == null ? null : buttons.findById(in.buttonId())
                .filter(b -> b.isActive() && b.getGarment() == buttonUse)
                .orElseThrow(() -> unprocessable("The buttons you chose are no longer available. Please choose again."));
        int quantity = (shirt || trouser) && in.quantity() != null ? in.quantity() : 1;
        BigDecimal times = BigDecimal.valueOf(quantity);
        BigDecimal clothMetres = rule.getClothMetres().multiply(times);
        BigDecimal liningMetres = lining == null ? null : rule.getLiningMetres().multiply(times);
        // Stock the shop tracks must cover this garment. The order being changed gave its metres back above.
        requireStock(stock.free(fabric, order.getId()), clothMetres,
                "There is not enough of this cloth left for your order. Please choose another cloth.");
        if (lining != null && liningMetres.signum() > 0) {
            requireStock(stock.free(lining, order.getId()), liningMetres,
                    "There is not enough of this lining left. Please choose another lining.");
        }
        // Piping, like the threads, may be any colour and is included in the price.
        String piping = standard ? null : ThreadColour.normalise(in.pipingColour());
        // Threads are not stock: the customer may have any colour, and it is included in the price.
        String holeThread = ThreadColour.normalise(in.buttonholeThreadColour());
        String monogram = trouser || waistcoat || in.monogram() == null ? "" : in.monogram().trim();
        if (shirt && monogram.length() > SHIRT_MONOGRAM_MAX) {
            throw unprocessable("A shirt monogram can have up to " + SHIRT_MONOGRAM_MAX + " characters.");
        }
        String monoThread = monogram.isEmpty() ? null : ThreadColour.normalise(in.monogramThreadColour());

        GarmentPricing.Quote quote = GarmentPricing.times(GarmentPricing.price(new GarmentPricing.Inputs(
                rule.getMakingPrice(), rule.getClothMetres(), rule.getLiningMetres(),
                fabric.getPricePerMetre(),
                lining == null ? null : lining.getPricePerMetre(),
                button == null ? null : button.getPricePerSet())), quantity);
        if (quote.total().compareTo(in.expectedTotal()) != 0) {
            // The customer saw a different total. Never charge a price they did not see.
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Prices have changed since you opened this page. Please review the new total and try again.");
        }

        OrderItem item = new OrderItem(order, 1);
        item.setGarment(garment);
        item.setTitle((quantity > 1 ? quantity + (shirt ? " bespoke shirts" : " pairs of bespoke trousers") : title(garment)) + " in " + fabric.getName());
        item.setTotal(quote.total());
        item.setFabricId(fabric.getId());
        item.setClothMetres(clothMetres);
        if (lining != null) {
            item.setLiningId(lining.getId());
            item.setLiningMetres(liningMetres);
        }
        quote.lines().forEach(l -> item.getPriceLines().add(new OrderPriceLine(l.label(), l.amount())));

        List<OrderOption> options = item.getOptions();
        options.add(new OrderOption("fabric", "Cloth", fabric.getId().toString(),
                fabric.getName() + ", " + fabric.getBrand().getName(), fabric.getId()));
        if (shirt || trouser) {
            String one = shirt ? "1 shirt" : "1 pair";
            String many = quantity + (shirt ? " shirts" : " pairs");
            options.add(new OrderOption("quantity", "Quantity", String.valueOf(quantity), quantity == 1 ? one : many, null));
        } else if (!standard) {
            options.add(new OrderOption("construction", "Construction", construction.name(), label(construction), null));
        }
        if (lining != null) {
            options.add(new OrderOption("lining", "Lining", lining.getId().toString(), lining.getName(), lining.getId()));
        }
        if (button != null) {
            options.add(new OrderOption("buttons", "Buttons", button.getId().toString(), button.getName(), button.getId()));
        }
        if (!standard) {
            options.add(piping == null
                    ? new OrderOption("piping", "Piping", "match", "Match the lining", null)
                    : new OrderOption("piping", "Piping", piping, ThreadColour.describe(piping), null));
        }
        options.add(holeThread == null
                ? new OrderOption("thread", "Buttonhole thread", "tonal", "Matched to cloth", null)
                : new OrderOption("thread", "Buttonhole thread", holeThread, ThreadColour.describe(holeThread), null));
        if (!monogram.isEmpty()) {
            options.add(new OrderOption("monogram", "Monogram", "text", monogram, null));
            if (monoThread != null) {
                options.add(new OrderOption("monoThread", "Monogram thread", monoThread, ThreadColour.describe(monoThread), null));
            }
        }
        Set<String> seen = new HashSet<>(STOCK_KEYS);
        for (OptionInput o : in.options()) {
            if (seen.add(o.key())) {
                options.add(new OrderOption(o.key(), clean(o.name()), o.value(), clean(o.label()), null));
            }
        }

        item.setMeasurementMode(in.measurementMode());
        item.setMeasurementUnit(in.measurementUnit());
        if (in.measurementMode() == MeasurementMode.OWN) {
            addMeasurements(item, in);
        }
        return item;
    }

    private void addMeasurements(OrderItem item, OrderInput in) {
        List<MeasurementCheck.Spec> specs = measurementGuides
                .findAllByGarmentAndActiveTrueOrderBySortOrderAscNameAsc(in.garment()).stream()
                .map(m -> new MeasurementCheck.Spec(m.getCode(), m.getName(), m.getMinCm(), m.getMaxCm(), m.isRequired()))
                .toList();
        Map<String, BigDecimal> given = new HashMap<>();
        for (MeasurementInput m : in.measurements()) {
            given.putIfAbsent(m.code(), m.valueCm());
        }
        try {
            MeasurementCheck.check(specs, given)
                    .forEach(a -> item.getMeasurements().add(new OrderMeasurement(a.code(), a.name(), a.valueCm())));
        } catch (MeasurementCheck.InvalidMeasurementException e) {
            throw unprocessable(e.getMessage());
        }
    }

    /** Null stock means the shop does not track it: there is always enough. */
    private static void requireStock(BigDecimal free, BigDecimal needed, String message) {
        if (free != null && free.compareTo(needed) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }

    /** The customer's own order, or 404: one customer can never reach another's. */
    public CustomerOrder own(Customer customer, UUID id) {
        return orders.findByIdAndCustomerId(id, customer.getId()).orElseThrow(OrderService::notFound);
    }

    /** See {@link CustomerOrder#customerMayChange()}. */
    private static void requireOpen(CustomerOrder order) {
        if (!order.customerMayChange()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    order.getPaymentStatus() == PaymentStatus.UNPAID
                            ? "Your tailor has already confirmed this order. Please contact us to change it."
                            : "This order has been paid for, so it can no longer be changed here. Please contact us and we will help.");
        }
    }

    private static String title(Garment garment) {
        return switch (garment) {
            case JACKET -> "Bespoke jacket";
            case TROUSER -> "Bespoke trousers";
            case WAISTCOAT -> "Bespoke waistcoat";
            case SHIRT -> "Bespoke shirt";
            case SUIT -> "Bespoke suit";
            case THREE_PIECE -> "Bespoke three-piece suit";
        };
    }

    private static String label(Construction construction) {
        return switch (construction) {
            case FULL_CANVAS -> "Full canvas";
            case HALF_CANVAS -> "Half canvas";
            case FUSED -> "Fused";
            case STANDARD -> "Standard";
        };
    }

    /** Free text is kept on one line with no control characters; blank becomes null. */
    static String clean(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.replaceAll("\\p{Cntrl}+", " ").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    private static ResponseStatusException unprocessable(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found.");
    }
}
