package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.catalogue.CatalogueDtos.BrandInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.BrandView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.ButtonInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.ButtonView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.FabricInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.FabricView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.LiningInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.LiningView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.MeasurementDefInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.MeasurementDefView;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.BrandRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.ButtonRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.FabricRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.LiningRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.MeasurementRepository;
import com.mdsbespoke.tailor.media.MediaService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Staff-side create / update / delete for brands, cloths, linings and buttons. */
@Service
@Transactional
public class CatalogueAdminService {

    private final BrandRepository brands;
    private final FabricRepository fabrics;
    private final LiningRepository linings;
    private final ButtonRepository buttons;
    private final MeasurementRepository measurements;
    private final MediaService media;
    private final StockService stock;

    public CatalogueAdminService(BrandRepository brands, FabricRepository fabrics, LiningRepository linings,
                                 ButtonRepository buttons, MeasurementRepository measurements,
                                 MediaService media, StockService stock) {
        this.stock = stock;
        this.brands = brands;
        this.fabrics = fabrics;
        this.linings = linings;
        this.buttons = buttons;
        this.measurements = measurements;
        this.media = media;
    }

    // ---------- brands ----------

    @Transactional(readOnly = true)
    public List<BrandView> listBrands() {
        return brands.findAllByOrderBySortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList();
    }

    public BrandView createBrand(BrandInput in) {
        FabricBrand brand = new FabricBrand();
        apply(brand, in);
        return CatalogueMapper.view(brands.saveAndFlush(brand));
    }

    public BrandView updateBrand(UUID id, BrandInput in) {
        FabricBrand brand = brands.findById(id).orElseThrow(CatalogueAdminService::notFound);
        apply(brand, in);
        return CatalogueMapper.view(brands.saveAndFlush(brand));
    }

    public void deleteBrand(UUID id) {
        FabricBrand brand = brands.findById(id).orElseThrow(CatalogueAdminService::notFound);
        if (fabrics.existsByBrandId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This brand still has cloths. Delete or move them first, or just switch the brand off.");
        }
        brands.delete(brand);
    }

    private static void apply(FabricBrand b, BrandInput in) {
        b.setName(in.name().trim());
        b.setOrigin(blankToNull(in.origin()));
        b.setDescription(blankToNull(in.description()));
        b.setActive(in.active());
    }

    // ---------- fabrics ----------

    @Transactional(readOnly = true)
    public List<FabricView> listFabrics() {
        Map<UUID, BigDecimal> ordered = stock.clothOrdered();
        return fabrics.findAllWithBrand().stream()
                .map(f -> CatalogueMapper.view(f, StockService.left(f.getStockMetres(), ordered.get(f.getId())))).toList();
    }

    public FabricView createFabric(FabricInput in) {
        Fabric fabric = new Fabric();
        apply(fabric, in, null);
        Fabric saved = fabrics.saveAndFlush(fabric);
        return CatalogueMapper.view(saved, stock.free(saved, null));
    }

    public FabricView updateFabric(UUID id, FabricInput in) {
        Fabric fabric = fabrics.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID oldImage = fabric.getImageId();
        apply(fabric, in, oldImage);
        Fabric saved = fabrics.saveAndFlush(fabric);
        dropReplacedImage(oldImage, saved.getImageId());
        return CatalogueMapper.view(saved, stock.free(saved, null));
    }

    public void deleteFabric(UUID id) {
        Fabric fabric = fabrics.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID image = fabric.getImageId();
        fabrics.delete(fabric);
        fabrics.flush();
        media.delete(image);
    }

    private void apply(Fabric f, FabricInput in, UUID currentImage) {
        f.setBrand(brands.findById(in.brandId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Choose a valid brand.")));
        f.setName(in.name().trim());
        f.setBunchCode(blankToNull(in.bunchCode()));
        f.setCollection(blankToNull(in.collection()));
        f.setComposition(blankToNull(in.composition()));
        f.setSuperGrade(in.superGrade());
        f.setYarnCount(blankToNull(in.yarnCount()));
        f.setUse(in.use() == null ? ClothUse.SUITING : in.use());
        f.setWeightGsm(in.weightGsm());
        f.setWeave(in.weave());
        // The garment is drawn from the photo. The colour is only a fallback, so an older page may still send one.
        if (in.baseColour() != null) {
            f.setBaseColour(in.baseColour().toLowerCase());
        } else if (f.getBaseColour() == null) {
            f.setBaseColour(NO_COLOUR);
        }
        f.setColourName(blankToNull(in.colourName()));
        f.setSeason(in.season());
        f.setPricePerMetre(in.pricePerMetre());
        f.setImageId(checkedImage(in.imageId(), currentImage));
        f.setDescription(blankToNull(in.description()));
        f.setActive(in.active());
        BigDecimal free = f.getId() == null ? null : stock.free(f, null);
        if (changed(in.stockMetres(), free)) {
            f.setStockMetres(in.stockMetres());
            f.setStockCountedAt(in.stockMetres() == null ? null : Instant.now());
        }
    }

    // ---------- linings ----------

    @Transactional(readOnly = true)
    public List<LiningView> listLinings() {
        Map<UUID, BigDecimal> ordered = stock.liningOrdered();
        return linings.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(l -> CatalogueMapper.view(l, StockService.left(l.getStockMetres(), ordered.get(l.getId())))).toList();
    }

    public LiningView createLining(LiningInput in) {
        Lining lining = new Lining();
        apply(lining, in, null);
        Lining saved = linings.saveAndFlush(lining);
        return CatalogueMapper.view(saved, stock.free(saved, null));
    }

    public LiningView updateLining(UUID id, LiningInput in) {
        Lining lining = linings.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID oldImage = lining.getImageId();
        apply(lining, in, oldImage);
        Lining saved = linings.saveAndFlush(lining);
        dropReplacedImage(oldImage, saved.getImageId());
        return CatalogueMapper.view(saved, stock.free(saved, null));
    }

    public void deleteLining(UUID id) {
        Lining lining = linings.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID image = lining.getImageId();
        linings.delete(lining);
        linings.flush();
        media.delete(image);
    }

    private void apply(Lining l, LiningInput in, UUID currentImage) {
        l.setName(in.name().trim());
        l.setBrand(blankToNull(in.brand()));
        l.setCollection(blankToNull(in.collection()));
        l.setMaterial(in.material());
        l.setQuality(in.quality());
        l.setPattern(in.pattern());
        l.setBaseColour(colourOrPhoto(in.baseColour(), in.imageId(), l.getBaseColour()));
        l.setAccentColour(lower(blankToNull(in.accentColour())));
        l.setColourName(blankToNull(in.colourName()));
        l.setPricePerMetre(in.pricePerMetre());
        l.setImageId(checkedImage(in.imageId(), currentImage));
        l.setDescription(blankToNull(in.description()));
        l.setActive(in.active());
        BigDecimal free = l.getId() == null ? null : stock.free(l, null);
        if (changed(in.stockMetres(), free)) {
            l.setStockMetres(in.stockMetres());
            l.setStockCountedAt(in.stockMetres() == null ? null : Instant.now());
        }
    }

    // ---------- buttons ----------

    @Transactional(readOnly = true)
    public List<ButtonView> listButtons() {
        return buttons.findAllByOrderBySortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList();
    }

    public ButtonView createButton(ButtonInput in) {
        ButtonStyle button = new ButtonStyle();
        apply(button, in, null);
        return CatalogueMapper.view(buttons.saveAndFlush(button));
    }

    public ButtonView updateButton(UUID id, ButtonInput in) {
        ButtonStyle button = buttons.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID oldImage = button.getImageId();
        apply(button, in, oldImage);
        ButtonStyle saved = buttons.saveAndFlush(button);
        dropReplacedImage(oldImage, saved.getImageId());
        return CatalogueMapper.view(saved);
    }

    public void deleteButton(UUID id) {
        ButtonStyle button = buttons.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID image = button.getImageId();
        buttons.delete(button);
        buttons.flush();
        media.delete(image);
    }

    private void apply(ButtonStyle b, ButtonInput in, UUID currentImage) {
        b.setName(in.name().trim());
        b.setCollection(blankToNull(in.collection()));
        b.setMaterial(in.material());
        b.setFinish(blankToNull(in.finish()));
        b.setGarment(in.garment() == null ? ButtonUse.SUIT : in.garment());
        b.setBaseColour(colourOrPhoto(in.baseColour(), in.imageId(), b.getBaseColour()));
        b.setRimColour(lower(blankToNull(in.rimColour())));
        b.setColourName(blankToNull(in.colourName()));
        b.setSizeLigne(in.sizeLigne());
        b.setPricePerSet(in.pricePerSet());
        b.setImageId(checkedImage(in.imageId(), currentImage));
        b.setDescription(blankToNull(in.description()));
        b.setActive(in.active());
    }

    // ---------- measurement guides ----------

    @Transactional(readOnly = true)
    public List<MeasurementDefView> listMeasurements() {
        return measurements.findAllByOrderByGarmentAscSortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList();
    }

    public MeasurementDefView createMeasurement(MeasurementDefInput in) {
        MeasurementDefinition m = new MeasurementDefinition();
        apply(m, in, null);
        return CatalogueMapper.view(measurements.saveAndFlush(m));
    }

    public MeasurementDefView updateMeasurement(UUID id, MeasurementDefInput in) {
        MeasurementDefinition m = measurements.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID oldImage = m.getImageId();
        apply(m, in, oldImage);
        MeasurementDefinition saved = measurements.saveAndFlush(m);
        dropReplacedImage(oldImage, saved.getImageId());
        return CatalogueMapper.view(saved);
    }

    public void deleteMeasurement(UUID id) {
        MeasurementDefinition m = measurements.findById(id).orElseThrow(CatalogueAdminService::notFound);
        UUID image = m.getImageId();
        measurements.delete(m);
        measurements.flush();
        media.delete(image);
    }

    private void apply(MeasurementDefinition m, MeasurementDefInput in, UUID currentImage) {
        if (in.maxCm().compareTo(in.minCm()) <= 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "The largest value must be more than the smallest.");
        }
        m.setGarment(in.garment());
        m.setCode(in.code().trim());
        m.setName(in.name().trim());
        m.setInstructions(in.instructions().trim());
        m.setTip(blankToNull(in.tip()));
        m.setMinCm(in.minCm());
        m.setMaxCm(in.maxCm());
        m.setImageId(checkedImage(in.imageId(), currentImage));
        m.setRequired(in.required());
        m.setActive(in.active());
        m.setSortOrder(in.sortOrder());
    }

    // ---------- helpers ----------

    /** Stored for an item drawn from its photo, which needs no colour of its own. */
    private static final String NO_COLOUR = "#808080";

    /**
     * An item with a photo is drawn from the photo, so its colour may be left out; one with no photo needs a colour.
     * Leaving the colour out keeps the one already stored.
     */
    private static String colourOrPhoto(String colour, UUID imageId, String current) {
        if (colour != null) {
            return colour.toLowerCase();
        }
        if (imageId == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Add a photo, or choose a colour to draw it in.");
        }
        return current != null ? current : NO_COLOUR;
    }

    /**
     * True when staff typed a new stock figure. The form shows the metres free now, so saving it unchanged keeps
     * counting from the last time it was set; a different figure starts counting again from now.
     */
    static boolean changed(BigDecimal typed, BigDecimal freeNow) {
        if (typed == null || freeNow == null) {
            return typed != freeNow;
        }
        return typed.compareTo(freeNow) != 0;
    }

    /** A picture id must refer to a stored upload; keeping the existing one is always allowed. */
    private UUID checkedImage(UUID requested, UUID current) {
        if (requested == null || Objects.equals(requested, current)) {
            return requested;
        }
        if (!media.exists(requested)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "That picture was not found. Upload it again.");
        }
        return requested;
    }

    private void dropReplacedImage(UUID oldImage, UUID newImage) {
        if (oldImage != null && !Objects.equals(oldImage, newImage)) {
            media.delete(oldImage);
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found.");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String lower(String value) {
        return value == null ? null : value.toLowerCase();
    }
}
