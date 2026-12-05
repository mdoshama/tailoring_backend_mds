package com.mdsbespoke.tailor.home;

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
import lombok.Setter;

/** One section of the customer home page, written and pictured by staff. */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "home_section")
public class HomeSection extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "layout", nullable = false, length = 8)
    private HomeLayout layout;

    @Column(name = "eyebrow", length = 60)
    private String eyebrow;

    @Column(name = "title", nullable = false, length = 90)
    private String title;

    @Column(name = "body", length = 300)
    private String body;

    @Column(name = "primary_label", length = 40)
    private String primaryLabel;

    @Column(name = "primary_link", length = 200)
    private String primaryLink;

    @Column(name = "secondary_label", length = 40)
    private String secondaryLabel;

    @Column(name = "secondary_link", length = 200)
    private String secondaryLink;

    @Column(name = "image_id")
    private UUID imageId;

    @Column(name = "image_alt", length = 160)
    private String imageAlt;

    @Enumerated(EnumType.STRING)
    @Column(name = "text_colour", nullable = false, length = 8)
    private HomeText textColour = HomeText.DARK;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    static HomeSection blank() {
        return new HomeSection();
    }
}
