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

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "button_style")
public class ButtonStyle extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 120)
    private String name;

    /** The book or card the button comes from. */
    @Column(name = "collection", length = 120)
    private String collection;

    @Enumerated(EnumType.STRING)
    @Column(name = "material", length = 24)
    private ButtonMaterial material;

    @Column(name = "finish", length = 60)
    private String finish;

    /** Which garments the button is for: jacket and suit buttons, or shirt buttons. */
    @Enumerated(EnumType.STRING)
    @Column(name = "garment", nullable = false, length = 8)
    private ButtonUse garment = ButtonUse.SUIT;

    @Column(name = "base_colour", nullable = false, length = 7)
    private String baseColour;

    @Column(name = "rim_colour", length = 7)
    private String rimColour;

    @Column(name = "colour_name", length = 60)
    private String colourName;

    /** Button diameter in lignes (40 lignes = 1 inch): 32L front, 24L cuff are typical on a jacket. */
    @Column(name = "size_ligne")
    private Integer sizeLigne;

    @Column(name = "price_per_set", nullable = false, precision = 12, scale = 2)
    private BigDecimal pricePerSet;

    @Column(name = "image_id")
    private UUID imageId;

    @Column(name = "description", length = 600)
    private String description;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
