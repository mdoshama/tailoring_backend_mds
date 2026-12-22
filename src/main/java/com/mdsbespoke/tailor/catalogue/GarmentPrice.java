package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The shop's making charge for one garment, and the cloth and lining a regular size takes.
 * There is one row per garment, created by the database migration: staff change the figures, never the rows.
 * A jacket, suit or three-piece suit adds the price of the chosen canvas ({@link CanvasPrice}).
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "garment_price")
public class GarmentPrice extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "garment", nullable = false, updatable = false, unique = true, length = 16)
    private Garment garment;

    @Column(name = "making_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal makingPrice;

    @Column(name = "cloth_metres", nullable = false, precision = 4, scale = 2)
    private BigDecimal clothMetres;

    @Column(name = "lining_metres", nullable = false, precision = 4, scale = 2)
    private BigDecimal liningMetres;

    /** Whether the garment can be ordered online at this price. */
    @Column(name = "active", nullable = false)
    private boolean active;
}
