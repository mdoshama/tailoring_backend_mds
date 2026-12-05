package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "fabric")
public class Fabric extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private FabricBrand brand;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    /** The merchant's own bunch / book number, so staff can match a cloth to the physical book. */
    @Column(name = "bunch_code", length = 60)
    private String bunchCode;

    @Column(name = "collection", length = 120)
    private String collection;

    @Column(name = "composition", nullable = false, length = 160)
    private String composition;

    @Column(name = "super_grade")
    private Integer superGrade;

    /** Shirtings: the yarn count and ply as the mill writes it, e.g. "100/2". */
    @Column(name = "yarn_count", length = 20)
    private String yarnCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "cloth_use", nullable = false, length = 12)
    private ClothUse use = ClothUse.SUITING;

    @Column(name = "weight_gsm", nullable = false)
    private int weightGsm;

    @Enumerated(EnumType.STRING)
    @Column(name = "weave", nullable = false, length = 24)
    private Weave weave;

    @Column(name = "base_colour", nullable = false, length = 7)
    private String baseColour;

    @Column(name = "colour_name", length = 60)
    private String colourName;

    @Enumerated(EnumType.STRING)
    @Column(name = "season", nullable = false, length = 24)
    private Season season;

    @Column(name = "price_per_metre", nullable = false, precision = 12, scale = 2)
    private BigDecimal pricePerMetre;

    @Column(name = "image_id")
    private UUID imageId;

    @Column(name = "description", length = 600)
    private String description;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** Metres on the shelf and free for new orders when staff last set it; null when stock is not tracked. */
    @Column(name = "stock_metres", precision = 8, scale = 2)
    private BigDecimal stockMetres;

    /** When staff last set {@link #stockMetres}. Orders placed since then are taken off it. */
    @Column(name = "stock_counted_at")
    private Instant stockCountedAt;
}
