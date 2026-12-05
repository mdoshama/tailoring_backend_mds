package com.mdsbespoke.tailor.home;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class HomeDtos {

    private HomeDtos() {
    }

    public record SectionInput(
            @NotNull HomeLayout layout,
            @Size(max = 60) String eyebrow,
            @NotBlank @Size(max = 90) String title,
            @Size(max = 300) String body,
            @Size(max = 40) String primaryLabel,
            @Size(max = 200) String primaryLink,
            @Size(max = 40) String secondaryLabel,
            @Size(max = 200) String secondaryLink,
            UUID imageId,
            @Size(max = 160) String imageAlt,
            HomeText textColour,
            boolean active,
            @Min(0) @Max(100000) int sortOrder) {
    }

    /** What staff see and edit. */
    public record SectionView(UUID id, HomeLayout layout, String eyebrow, String title, String body,
                              String primaryLabel, String primaryLink, String secondaryLabel, String secondaryLink,
                              UUID imageId, String imageUrl, String thumbUrl, Integer imageWidth, Integer imageHeight,
                              String imageAlt, HomeText textColour, boolean active, int sortOrder) {
    }

    /** What customers are sent: the sections that are switched on, in order. */
    public record HomeView(List<SectionView> sections) {
    }
}
