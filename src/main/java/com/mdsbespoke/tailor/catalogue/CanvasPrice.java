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
 * What one canvas (fused, half canvas, full canvas) adds to the making charge of a jacket, suit or three-piece suit.
 * One row per canvas, created by the database migration. A price of 0 means the canvas is included.
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "canvas_price")
public class CanvasPrice extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "construction", nullable = false, updatable = false, unique = true, length = 16)
    private Construction construction;

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    /** Whether customers are offered this canvas. */
    @Column(name = "active", nullable = false)
    private boolean active;
}
