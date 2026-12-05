package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.catalogue.CatalogueDtos.BrandView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.CatalogueView;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.BrandRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.ButtonRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.FabricRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.LiningRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.MakingPriceRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.MeasurementRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.TrimRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** What customers see: only items that staff have switched on. */
@RestController
@RequestMapping("/api/v1/public/catalogue")
public class PublicCatalogueController {

    private final BrandRepository brands;
    private final FabricRepository fabrics;
    private final LiningRepository linings;
    private final ButtonRepository buttons;
    private final MakingPriceRepository making;
    private final TrimRepository trims;
    private final MeasurementRepository measurements;
    private final StockService stock;

    public PublicCatalogueController(BrandRepository brands, FabricRepository fabrics, LiningRepository linings,
                                     ButtonRepository buttons, MakingPriceRepository making, TrimRepository trims,
                                     MeasurementRepository measurements, StockService stock) {
        this.stock = stock;
        this.making = making;
        this.trims = trims;
        this.measurements = measurements;
        this.brands = brands;
        this.fabrics = fabrics;
        this.linings = linings;
        this.buttons = buttons;
    }

    @GetMapping
    ResponseEntity<CatalogueView> catalogue() {
        Map<UUID, BigDecimal> clothOrdered = stock.clothOrdered();
        Map<UUID, BigDecimal> liningOrdered = stock.liningOrdered();
        List<BrandView> brandViews = brands.findAllByActiveTrueOrderBySortOrderAscNameAsc().stream()
                .map(CatalogueMapper::view).toList();
        CatalogueView body = new CatalogueView(
                "USD",
                brandViews,
                fabrics.findAllPublic().stream().map(f -> CatalogueMapper.view(f, StockService.left(f.getStockMetres(), clothOrdered.get(f.getId())))).toList(),
                linings.findAllByActiveTrueOrderBySortOrderAscNameAsc().stream()
                        .map(l -> CatalogueMapper.view(l, StockService.left(l.getStockMetres(), liningOrdered.get(l.getId())))).toList(),
                buttons.findAllByActiveTrueOrderBySortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList(),
                making.findAllByActiveTrueOrderByGarmentAscConstructionAsc().stream().map(CatalogueMapper::view).toList(),
                trims.findAllByActiveTrueOrderByKindAscSortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList(),
                measurements.findAllByActiveTrueOrderByGarmentAscSortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList());
        // No caching: cloth staff switch on must show the next time a customer opens the designer.
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
