package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * What the shop adds to an order at checkout and where it hears about new orders.
 * One row, created by the database migration: staff change its figures, never the row.
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "shop_settings")
public class ShopSettings extends BaseEntity {

    /** A flat charge on every order; zero means delivery is free. */
    @Column(name = "delivery_charge", nullable = false, precision = 12, scale = 2)
    private BigDecimal deliveryCharge;

    /** Sales tax as a percentage of the garments; zero means none is charged. */
    @Column(name = "tax_rate_percent", nullable = false, precision = 6, scale = 3)
    private BigDecimal taxRatePercent;

    /** Where a notice of every new order is sent; null when the shop wants none. */
    @Column(name = "order_email", length = 254)
    private String orderEmail;
}
