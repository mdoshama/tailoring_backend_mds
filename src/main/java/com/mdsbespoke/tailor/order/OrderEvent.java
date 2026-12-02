package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One thing that happened to an order, and who did it. Entries are only ever added, never changed,
 * so together they are the order's history and the record of every staff action.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "order_event")
public class OrderEvent extends BaseEntity {

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 24)
    private OrderEventKind kind;

    /** The staff member who did it; empty when it was the customer. */
    @Column(name = "actor_id", updatable = false)
    private UUID actorId;

    /** The name as it was at the time, so the history still reads correctly after an account changes. */
    @Column(name = "actor_name", nullable = false, updatable = false, length = 120)
    private String actorName;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", updatable = false, length = 20)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", updatable = false, length = 20)
    private OrderStatus toStatus;

    @Column(name = "message", updatable = false, length = 1000)
    private String message;

    OrderEvent(UUID orderId, OrderEventKind kind, UUID actorId, String actorName, OrderStatus fromStatus,
               OrderStatus toStatus, String message) {
        this.orderId = orderId;
        this.kind = kind;
        this.actorId = actorId;
        this.actorName = actorName;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.message = message;
    }
}
