package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.catalogue.CatalogueDtos.CanvasPriceInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.CanvasPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.GarmentPriceInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.GarmentPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.PricesView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.TrimInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.TrimView;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.CanvasPriceRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.GarmentPriceRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.TrimRepository;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Staff-side prices: one making charge per garment, one price per canvas, and the retired trims list.
 * The price rows are fixed (created by the migration), so staff only ever change figures here.
 */
@Service
@Transactional
public class PricingAdminService {

    /** The order the price list is shown in. */
    private static final List<Garment> GARMENT_ORDER =
            List.of(Garment.SUIT, Garment.THREE_PIECE, Garment.JACKET, Garment.TROUSER, Garment.WAISTCOAT, Garment.SHIRT);
    private static final List<Construction> CANVAS_ORDER =
            List.of(Construction.FUSED, Construction.HALF_CANVAS, Construction.FULL_CANVAS, Construction.STANDARD);

    private final GarmentPriceRepository garments;
    private final CanvasPriceRepository canvases;
    private final TrimRepository trims;

    public PricingAdminService(GarmentPriceRepository garments, CanvasPriceRepository canvases, TrimRepository trims) {
        this.garments = garments;
        this.canvases = canvases;
        this.trims = trims;
    }

    /** The whole price list, garments and canvases each in a fixed order. */
    @Transactional(readOnly = true)
    public PricesView prices() {
        return new PricesView(
                garments.findAll().stream()
                        .sorted(Comparator.comparingInt((GarmentPrice g) -> GARMENT_ORDER.indexOf(g.getGarment())))
                        .map(CatalogueMapper::view).toList(),
                canvases.findAll().stream()
                        .sorted(Comparator.comparingInt((CanvasPrice c) -> CANVAS_ORDER.indexOf(c.getConstruction())))
                        .map(CatalogueMapper::view).toList());
    }

    public GarmentPriceView updateGarment(Garment garment, GarmentPriceInput in) {
        GarmentPrice g = garments.findByGarment(garment).orElseThrow(PricingAdminService::notFound);
        g.setMakingPrice(in.makingPrice());
        g.setClothMetres(in.clothMetres());
        // A garment with no lining keeps none, whatever is sent.
        g.setLiningMetres(PriceBook.WITH_LINING.contains(garment) ? in.liningMetres() : BigDecimal.ZERO);
        g.setActive(in.active());
        return CatalogueMapper.view(garments.saveAndFlush(g));
    }

    public CanvasPriceView updateCanvas(Construction construction, CanvasPriceInput in) {
        CanvasPrice c = canvases.findByConstruction(construction).orElseThrow(PricingAdminService::notFound);
        c.setPrice(in.price());
        c.setActive(in.active());
        return CatalogueMapper.view(canvases.saveAndFlush(c));
    }

    @Transactional(readOnly = true)
    public List<TrimView> listTrims() {
        return trims.findAllByOrderByKindAscSortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList();
    }

    public TrimView createTrim(TrimInput in) {
        Trim t = new Trim();
        apply(t, in);
        return CatalogueMapper.view(trims.saveAndFlush(t));
    }

    public TrimView updateTrim(UUID id, TrimInput in) {
        Trim t = trims.findById(id).orElseThrow(PricingAdminService::notFound);
        apply(t, in);
        return CatalogueMapper.view(trims.saveAndFlush(t));
    }

    public void deleteTrim(UUID id) {
        trims.delete(trims.findById(id).orElseThrow(PricingAdminService::notFound));
    }

    private static void apply(Trim t, TrimInput in) {
        t.setKind(in.kind());
        t.setName(in.name().trim());
        t.setColour(in.colour().toLowerCase());
        t.setPrice(in.price());
        t.setActive(in.active());
        t.setSortOrder(in.sortOrder());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found.");
    }
}
