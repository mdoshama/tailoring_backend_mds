package com.mdsbespoke.tailor.catalogue;

import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.Query;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cloth and lining stock, in metres, worked out from placed orders.
 * <p>
 * Staff set how many metres are on the shelf and free for new orders; the time they set it is kept.
 * Every order placed after that takes its metres off. Orders waiting for card payment and cancelled
 * orders take nothing, so a cancelled order gives its metres back by itself. An item with no stock
 * figure is not tracked and can always be ordered.
 * <p>
 * Native SQL so the catalogue does not depend on the order classes: the statuses below are
 * {@code OrderStatus} names, kept in step by hand.
 */
@Service
@Transactional(readOnly = true)
public class StockService {

    /** Steps at which an order holds its cloth: paid, or cash on delivery, and not cancelled. */
    private static final String HOLDS_CLOTH = "('SUBMITTED', 'CONFIRMED', 'IN_PRODUCTION', 'READY', 'DELIVERED')";
    /** Stands for "no order to leave out" in the queries below. */
    private static final UUID NONE = new UUID(0L, 0L);

    private final EntityManager em;

    public StockService(EntityManager em) {
        this.em = em;
    }

    /** Metres ordered since each tracked cloth was last counted, by cloth id. Cloths with no orders are absent. */
    public Map<UUID, BigDecimal> clothOrdered() {
        return ordered("fabric", "fabric_id", "cloth_metres");
    }

    /** The same for linings. */
    public Map<UUID, BigDecimal> liningOrdered() {
        return ordered("lining", "lining_id", "lining_metres");
    }

    /** Metres of this cloth still free, leaving out one order (the one being changed); null when not tracked. */
    public BigDecimal free(Fabric f, UUID leaveOut) {
        return free(f.getStockMetres(), f.getStockCountedAt(), f.getId(), "fabric_id", "cloth_metres", leaveOut);
    }

    /** Metres of this lining still free, leaving out one order; null when not tracked. */
    public BigDecimal free(Lining l, UUID leaveOut) {
        return free(l.getStockMetres(), l.getStockCountedAt(), l.getId(), "lining_id", "lining_metres", leaveOut);
    }

    /** What is left of a stock figure once the metres ordered are taken off; never below zero. Null stays null. */
    public static BigDecimal left(BigDecimal stock, BigDecimal ordered) {
        if (stock == null) {
            return null;
        }
        BigDecimal left = ordered == null ? stock : stock.subtract(ordered);
        return left.signum() < 0 ? BigDecimal.ZERO.setScale(2) : left.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal free(BigDecimal stock, Instant countedAt, UUID id, String idColumn, String metresColumn, UUID leaveOut) {
        if (stock == null || countedAt == null) {
            return null;
        }
        Query q = em.createNativeQuery(
                "select coalesce(sum(i." + metresColumn + "), 0) from order_item i "
                        + "join customer_order o on o.id = i.order_id "
                        + "where i." + idColumn + " = :id and o.placed_at >= :since and o.id <> :leaveOut "
                        + "and o.status in " + HOLDS_CLOTH)
                .setParameter("id", id)
                .setParameter("since", countedAt)
                .setParameter("leaveOut", leaveOut == null ? NONE : leaveOut);
        // Read what is already saved; never write a half-built order out first.
        q.setFlushMode(FlushModeType.COMMIT);
        return left(stock, decimal(q.getSingleResult()));
    }

    private Map<UUID, BigDecimal> ordered(String table, String idColumn, String metresColumn) {
        Query q = em.createNativeQuery(
                "select i." + idColumn + ", coalesce(sum(i." + metresColumn + "), 0) from order_item i "
                        + "join customer_order o on o.id = i.order_id "
                        + "join " + table + " s on s.id = i." + idColumn + " "
                        + "where s.stock_counted_at is not null and o.placed_at >= s.stock_counted_at "
                        + "and o.status in " + HOLDS_CLOTH + " "
                        + "group by i." + idColumn);
        q.setFlushMode(FlushModeType.COMMIT);
        Map<UUID, BigDecimal> out = new HashMap<>();
        for (Object row : (List<?>) q.getResultList()) {
            Object[] cells = (Object[]) row;
            out.put(cells[0] instanceof UUID u ? u : UUID.fromString(String.valueOf(cells[0])), decimal(cells[1]));
        }
        return out;
    }

    private static BigDecimal decimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal b ? b : new BigDecimal(value.toString());
    }
}
