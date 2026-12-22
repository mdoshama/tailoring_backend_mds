package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.catalogue.CatalogueDtos.BrandView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.ButtonView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.FabricView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.LiningView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.CanvasPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.GarmentPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.MeasurementDefView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.TrimView;
import java.math.BigDecimal;
import java.util.UUID;

final class CatalogueMapper {

    private CatalogueMapper() {
    }

    static BrandView view(FabricBrand b) {
        return new BrandView(b.getId(), b.getName(), b.getOrigin(), b.getDescription(), b.isActive(), b.getSortOrder());
    }

    /** {@code free} is the metres still free for new orders (see {@link StockService}); null when not tracked. */
    static FabricView view(Fabric f, BigDecimal free) {
        FabricBrand b = f.getBrand();
        return new FabricView(f.getId(), b.getId(), b.getName(), f.getName(), f.getBunchCode(), f.getCollection(),
                f.getComposition(), f.getSuperGrade(), f.getYarnCount(), f.getUse(), f.getWeightGsm(), f.getWeave(), f.getBaseColour(),
                f.getColourName(), f.getSeason(), f.getPricePerMetre(), url(f.getImageId(), false),
                url(f.getImageId(), true), f.getImageId(), f.getDescription(), f.isActive(), f.getSortOrder(), free);
    }

    static LiningView view(Lining l, BigDecimal free) {
        return new LiningView(l.getId(), l.getName(), l.getBrand(), l.getCollection(), l.getMaterial(), l.getQuality(), l.getPattern(),
                l.getBaseColour(), l.getAccentColour(), l.getColourName(), l.getPricePerMetre(),
                url(l.getImageId(), false), url(l.getImageId(), true), l.getImageId(), l.getDescription(),
                l.isActive(), l.getSortOrder(), free);
    }

    static ButtonView view(ButtonStyle b) {
        return new ButtonView(b.getId(), b.getName(), b.getCollection(), b.getMaterial(), b.getFinish(), b.getGarment(), b.getBaseColour(), b.getRimColour(),
                b.getColourName(), b.getSizeLigne(), b.getPricePerSet(), url(b.getImageId(), false),
                url(b.getImageId(), true), b.getImageId(), b.getDescription(), b.isActive(), b.getSortOrder());
    }

    static GarmentPriceView view(GarmentPrice g) {
        return new GarmentPriceView(g.getGarment(), g.getMakingPrice(), g.getClothMetres(), g.getLiningMetres(), g.isActive(),
                PriceBook.WITH_CANVAS.contains(g.getGarment()), PriceBook.WITH_LINING.contains(g.getGarment()));
    }

    static CanvasPriceView view(CanvasPrice c) {
        return new CanvasPriceView(c.getConstruction(), c.getPrice(), c.isActive());
    }

    static TrimView view(Trim t) {
        return new TrimView(t.getId(), t.getKind(), t.getName(), t.getColour(), t.getPrice(), t.isActive(),
                t.getSortOrder());
    }

    static MeasurementDefView view(MeasurementDefinition m) {
        return new MeasurementDefView(m.getId(), m.getGarment(), m.getCode(), m.getName(), m.getInstructions(),
                m.getTip(), m.getMinCm(), m.getMaxCm(), url(m.getImageId(), false), url(m.getImageId(), true),
                m.getImageId(), m.isRequired(), m.isActive(), m.getSortOrder());
    }

    private static String url(UUID imageId, boolean thumb) {
        if (imageId == null) {
            return null;
        }
        return "/api/v1/public/media/" + imageId + (thumb ? "/thumb" : "");
    }
}
