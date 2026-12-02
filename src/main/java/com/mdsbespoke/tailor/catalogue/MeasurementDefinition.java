package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One body measurement the shop asks for when a garment is ordered, with the guidance shown to the
 * customer. Staff manage these per garment, so a new garment needs no new code.
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "measurement_definition")
public class MeasurementDefinition extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "garment", nullable = false, length = 16)
    private Garment garment;

    /** Stable key such as "chest". Orders store it, so it never changes once used. */
    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "instructions", nullable = false, length = 600)
    private String instructions;

    @Column(name = "tip", length = 300)
    private String tip;

    /** Sensible range in centimetres; values outside it are refused as typing mistakes. */
    @Column(name = "min_cm", nullable = false, precision = 6, scale = 1)
    private BigDecimal minCm;

    @Column(name = "max_cm", nullable = false, precision = 6, scale = 1)
    private BigDecimal maxCm;

    /** Optional picture showing where the tape goes. */
    @Column(name = "image_id")
    private UUID imageId;

    @Column(name = "required", nullable = false)
    private boolean required;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
