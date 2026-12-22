package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.catalogue.CatalogueDtos.MakingPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.CanvasPriceRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.GarmentPriceRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The shop's making prices as the designer and the order desk read them:
 * one making charge per garment, plus the chosen canvas for a jacket, suit or three-piece suit.
 */
@Service
@Transactional(readOnly = true)
public class PriceBook {

    /** Garments built on a canvas the customer chooses. Every other garment has one making charge and nothing to add. */
    public static final Set<Garment> WITH_CANVAS = EnumSet.of(Garment.JACKET, Garment.SUIT, Garment.THREE_PIECE);
    /** Garments with a lining to buy. */
    public static final Set<Garment> WITH_LINING = EnumSet.of(Garment.JACKET, Garment.SUIT, Garment.THREE_PIECE, Garment.WAISTCOAT);

    /**
     * What one garment costs to make and what a regular size takes.
     * {@code canvasPrice} is null for a garment with no canvas; zero means the canvas is included.
     */
    public record Rule(BigDecimal makingPrice, BigDecimal canvasPrice, BigDecimal clothMetres, BigDecimal liningMetres) {
    }

    private final GarmentPriceRepository garments;
    private final CanvasPriceRepository canvases;

    public PriceBook(GarmentPriceRepository garments, CanvasPriceRepository canvases) {
        this.garments = garments;
        this.canvases = canvases;
    }

    /** The rule for a garment the shop takes orders for, built the given way; empty when it cannot be ordered online. */
    public Optional<Rule> rule(Garment garment, Construction construction) {
        Optional<GarmentPrice> price = garments.findByGarment(garment).filter(GarmentPrice::isActive);
        if (price.isEmpty()) {
            return Optional.empty();
        }
        GarmentPrice g = price.get();
        if (!WITH_CANVAS.contains(garment)) {
            return construction == Construction.STANDARD
                    ? Optional.of(new Rule(g.getMakingPrice(), null, g.getClothMetres(), g.getLiningMetres()))
                    : Optional.empty();
        }
        return canvases.findByConstruction(construction).filter(CanvasPrice::isActive)
                .map(c -> new Rule(g.getMakingPrice(), c.getPrice(), g.getClothMetres(), g.getLiningMetres()));
    }

    /**
     * Every way a garment can be ordered, for the designer: one line per garment, or per garment and canvas.
     * {@code makingPrice} is the whole charge (making plus canvas); {@code canvasPrice} is the canvas's share of it.
     */
    public List<MakingPriceView> forCustomers() {
        List<CanvasPrice> offered = canvases.findAll().stream().filter(CanvasPrice::isActive)
                .sorted((a, b) -> a.getConstruction().compareTo(b.getConstruction())).toList();
        List<MakingPriceView> out = new ArrayList<>();
        for (Garment garment : Garment.values()) {
            GarmentPrice g = garments.findByGarment(garment).filter(GarmentPrice::isActive).orElse(null);
            if (g == null) {
                continue;
            }
            if (!WITH_CANVAS.contains(garment)) {
                out.add(new MakingPriceView(g.getId(), garment, Construction.STANDARD, g.getMakingPrice(),
                        g.getClothMetres(), g.getLiningMetres(), null, true, 0, null));
                continue;
            }
            for (CanvasPrice c : offered) {
                out.add(new MakingPriceView(g.getId(), garment, c.getConstruction(), g.getMakingPrice().add(c.getPrice()),
                        g.getClothMetres(), g.getLiningMetres(), null, true, 0, c.getPrice()));
            }
        }
        return out;
    }
}
