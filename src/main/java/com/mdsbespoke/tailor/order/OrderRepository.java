package com.mdsbespoke.tailor.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<CustomerOrder, UUID>, JpaSpecificationExecutor<CustomerOrder> {

    List<CustomerOrder> findAllByCustomerIdOrderByPlacedAtDesc(UUID customerId);

    /** A customer can only ever load their own order: the customer id is part of the lookup. */
    Optional<CustomerOrder> findByIdAndCustomerId(UUID id, UUID customerId);

    /** The customer's newest order at one step; with PENDING_PAYMENT, their bag. */
    Optional<CustomerOrder> findFirstByCustomerIdAndStatusOrderByPlacedAtDesc(UUID customerId, OrderStatus status);

    Optional<CustomerOrder> findByStripeSessionId(String stripeSessionId);

    Optional<CustomerOrder> findByStripePaymentIntent(String stripePaymentIntent);

    // ---------- figures for the dashboard ----------

    /** One row per step: [OrderStatus, Long]. */
    @Query("select o.status, count(o) from CustomerOrder o group by o.status")
    List<Object[]> countByStatus();

    long countByAssignedToIsNullAndStatusIn(Collection<OrderStatus> statuses);

    long countByAssignedToAndStatusIn(UUID assignedTo, Collection<OrderStatus> statuses);

    long countByPlacedAtAfter(Instant since);

    @Query("select coalesce(sum(o.total), 0) from CustomerOrder o where o.status in :statuses")
    BigDecimal sumTotal(@Param("statuses") Collection<OrderStatus> statuses);

    List<CustomerOrder> findTop5ByStatusOrderByPlacedAtAsc(OrderStatus status);

    List<CustomerOrder> findTop5ByOrderByPlacedAtDesc();

    List<CustomerOrder> findTop5ByStatusNotOrderByPlacedAtDesc(OrderStatus status);

    long countByPlacedAtAfterAndStatusNot(Instant since, OrderStatus status);

    List<CustomerOrder> findTop5ByAssignedToAndStatusInOrderByPlacedAtAsc(UUID assignedTo, Collection<OrderStatus> statuses);

    @Query(value = "select nextval('customer_order_number_seq')", nativeQuery = true)
    long nextOrderNumber();
}
