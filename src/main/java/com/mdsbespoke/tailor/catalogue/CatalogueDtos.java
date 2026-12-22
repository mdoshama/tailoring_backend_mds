package com.mdsbespoke.tailor.catalogue;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for the catalogue. Entities are never returned directly. */
public final class CatalogueDtos {

    static final String HEX = "^#[0-9a-fA-F]{6}$";
    static final String HEX_MSG = "Use a colour like #1e2942.";

    private CatalogueDtos() {
    }

    // ---------- requests (admin) ----------

    public record BrandInput(
            @NotBlank @Size(max = 80) String name,
            @Size(max = 80) String origin,
            @Size(max = 600) String description,
            boolean active) {
    }

    public record FabricInput(
            @NotNull UUID brandId,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 60) String bunchCode,
            @Size(max = 120) String collection,
            /** Optional technical details: staff enter a cloth by brand, number, book, description and price. */
            @Size(max = 160) String composition,
            @Min(80) @Max(250) Integer superGrade,
            /** Shirtings: yarn count and ply, e.g. "100/2". */
            @Size(max = 20) @Pattern(regexp = "^[0-9A-Za-z /x.+-]*$", message = "Use numbers and a slash, for example 100/2.") String yarnCount,
            /** Missing means a suiting, so an older admin page keeps working. */
            ClothUse use,
            @Min(60) @Max(800) Integer weightGsm,
            Weave weave,
            /** Optional: the cloth is drawn from its photo. Kept only for an old admin page. */
            @Pattern(regexp = HEX, message = HEX_MSG) String baseColour,
            @Size(max = 60) String colourName,
            Season season,
            @NotNull @DecimalMin("0.00") @DecimalMax("10000000.00") @Digits(integer = 8, fraction = 2) BigDecimal pricePerMetre,
            @NotNull(message = "Add a photo of the cloth: the designer draws the garment from it.") UUID imageId,
            @Size(max = 600) String description,
            boolean active,
            /** Metres free now; null when stock is not tracked. */
            @DecimalMin("0.00") @DecimalMax("100000.00") @Digits(integer = 6, fraction = 2) BigDecimal stockMetres) {
    }

    public record LiningInput(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 80) String brand,
            @Size(max = 120) String collection,
            /** Optional: a lining is entered by number, book, description and price. */
            LiningMaterial material,
            LiningQuality quality,
            LiningPattern pattern,
            /** Needed only when there is no photo. */
            @Pattern(regexp = HEX, message = HEX_MSG) String baseColour,
            @Pattern(regexp = HEX, message = HEX_MSG) String accentColour,
            @Size(max = 60) String colourName,
            @NotNull @DecimalMin("0.00") @DecimalMax("10000000.00") @Digits(integer = 8, fraction = 2) BigDecimal pricePerMetre,
            UUID imageId,
            @Size(max = 600) String description,
            boolean active,
            /** Metres free now; null when stock is not tracked. */
            @DecimalMin("0.00") @DecimalMax("100000.00") @Digits(integer = 6, fraction = 2) BigDecimal stockMetres) {
    }

    public record ButtonInput(
            @NotBlank @Size(max = 120) String name,
            /** The book or card the button comes from. */
            @Size(max = 120) String collection,
            /** Optional: a button is entered by number, book, description and price. */
            ButtonMaterial material,
            @Size(max = 60) String finish,
            ButtonUse garment,
            /** Needed only when there is no photo. */
            @Pattern(regexp = HEX, message = HEX_MSG) String baseColour,
            @Pattern(regexp = HEX, message = HEX_MSG) String rimColour,
            @Size(max = 60) String colourName,
            @Min(10) @Max(60) Integer sizeLigne,
            @NotNull @DecimalMin("0.00") @DecimalMax("10000000.00") @Digits(integer = 8, fraction = 2) BigDecimal pricePerSet,
            UUID imageId,
            @Size(max = 600) String description,
            boolean active) {
    }

    /** The making charge of one garment and what a regular size takes. */
    public record GarmentPriceInput(
            @NotNull @DecimalMin("0.00") @DecimalMax("10000000.00") @Digits(integer = 8, fraction = 2) BigDecimal makingPrice,
            @NotNull @DecimalMin("0.10") @DecimalMax("10.00") @Digits(integer = 2, fraction = 2) BigDecimal clothMetres,
            @NotNull @DecimalMin("0.00") @DecimalMax("10.00") @Digits(integer = 2, fraction = 2) BigDecimal liningMetres,
            boolean active) {
    }

    /** What one canvas adds to the making charge; 0 when it is included. */
    public record CanvasPriceInput(
            @NotNull @DecimalMin("0.00") @DecimalMax("10000000.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
            boolean active) {
    }

    public record TrimInput(
            @NotNull TrimKind kind,
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Pattern(regexp = HEX, message = HEX_MSG) String colour,
            @NotNull @DecimalMin("0.00") @DecimalMax("10000000.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
            boolean active,
            @Min(0) @Max(100000) int sortOrder) {
    }

    public record MeasurementDefInput(
            @NotNull Garment garment,
            @NotBlank @Size(max = 40) @Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "Use lower-case letters, digits and underscores, e.g. sleeve_length.") String code,
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Size(max = 600) String instructions,
            @Size(max = 300) String tip,
            @NotNull @DecimalMin("1.0") @DecimalMax("400.0") @Digits(integer = 3, fraction = 1) BigDecimal minCm,
            @NotNull @DecimalMin("1.0") @DecimalMax("400.0") @Digits(integer = 3, fraction = 1) BigDecimal maxCm,
            UUID imageId,
            boolean required,
            boolean active,
            @Min(0) @Max(100000) int sortOrder) {
    }

    // ---------- responses (admin and public share these) ----------

    public record BrandView(UUID id, String name, String origin, String description, boolean active, int sortOrder) {
    }

    public record FabricView(UUID id, UUID brandId, String brandName, String name, String bunchCode, String collection,
                             String composition, Integer superGrade, String yarnCount, ClothUse use, Integer weightGsm, Weave weave, String baseColour,
                             String colourName, Season season, BigDecimal pricePerMetre, String imageUrl,
                             String thumbUrl, UUID imageId, String description, boolean active, int sortOrder,
                             /** Metres free for new orders; null when stock is not tracked. */
                             BigDecimal stockMetres) {
    }

    public record LiningView(UUID id, String name, String brand, String collection, LiningMaterial material, LiningQuality quality,
                             LiningPattern pattern, String baseColour, String accentColour, String colourName,
                             BigDecimal pricePerMetre, String imageUrl, String thumbUrl, UUID imageId,
                             String description, boolean active, int sortOrder, BigDecimal stockMetres) {
    }

    public record ButtonView(UUID id, String name, String collection, ButtonMaterial material, String finish, ButtonUse garment,
                             String baseColour, String rimColour,
                             String colourName, Integer sizeLigne, BigDecimal pricePerSet, String imageUrl,
                             String thumbUrl, UUID imageId, String description, boolean active, int sortOrder) {
    }

    /**
     * One way a garment can be ordered, as the designer reads it. {@code makingPrice} is the whole making charge,
     * canvas included; {@code canvasPrice} is the canvas's share of it, null for a garment with no canvas.
     */
    public record MakingPriceView(UUID id, Garment garment, Construction construction, BigDecimal makingPrice,
                                  BigDecimal clothMetres, BigDecimal liningMetres, String description,
                                  boolean active, int sortOrder, BigDecimal canvasPrice) {
    }

    /** {@code usesCanvas}: the customer chooses a canvas for it. {@code usesLining}: it has a lining to buy. */
    public record GarmentPriceView(Garment garment, BigDecimal makingPrice, BigDecimal clothMetres,
                                   BigDecimal liningMetres, boolean active, boolean usesCanvas, boolean usesLining) {
    }

    public record CanvasPriceView(Construction construction, BigDecimal price, boolean active) {
    }

    /** The whole price list staff edit: six garments and three canvases. */
    public record PricesView(List<GarmentPriceView> garments, List<CanvasPriceView> canvases) {
    }

    public record TrimView(UUID id, TrimKind kind, String name, String colour, BigDecimal price, boolean active,
                           int sortOrder) {
    }

    public record MeasurementDefView(UUID id, Garment garment, String code, String name, String instructions,
                                     String tip, BigDecimal minCm, BigDecimal maxCm, String imageUrl,
                                     String thumbUrl, UUID imageId, boolean required, boolean active,
                                     int sortOrder) {
    }

    /** Everything the customer designer needs in one request, including the shop's pricing rules. */
    public record CatalogueView(String currency, List<BrandView> brands, List<FabricView> fabrics,
                                List<LiningView> linings, List<ButtonView> buttons,
                                List<MakingPriceView> making, List<TrimView> trims,
                                List<MeasurementDefView> measurements) {
    }
}
