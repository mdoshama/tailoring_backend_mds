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

/** The shop's making charge and cloth usage for one garment built one way (e.g. a half-canvas jacket). */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "making_price")
public class MakingPrice extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "garment", nullable = false, length = 16)
    private Garment garment;

    @Enumerated(EnumType.STRING)
    @Column(name = "construction", nullable = false, length = 16)
    private Construction construction;

    @Column(name = "making_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal makingPrice;

    @Column(name = "cloth_metres", nullable = false, precision = 4, scale = 2)
    private BigDecimal clothMetres;

    @Column(name = "lining_metres", nullable = false, precision = 4, scale = 2)
    private BigDecimal liningMetres;

    @Column(name = "description", length = 600)
    private String description;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
