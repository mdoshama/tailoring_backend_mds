package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "lining")
public class Lining extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "brand", length = 80)
    private String brand;

    @Column(name = "collection", length = 120)
    private String collection;

    @Enumerated(EnumType.STRING)
    @Column(name = "material", nullable = false, length = 24)
    private LiningMaterial material;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality", nullable = false, length = 16)
    private LiningQuality quality;

    @Enumerated(EnumType.STRING)
    @Column(name = "pattern", nullable = false, length = 16)
    private LiningPattern pattern;

    @Column(name = "base_colour", nullable = false, length = 7)
    private String baseColour;

    @Column(name = "accent_colour", length = 7)
    private String accentColour;

    @Column(name = "colour_name", length = 60)
    private String colourName;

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
