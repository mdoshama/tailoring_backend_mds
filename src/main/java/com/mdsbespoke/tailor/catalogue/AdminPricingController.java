package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.catalogue.CatalogueDtos.CanvasPriceInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.CanvasPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.GarmentPriceInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.GarmentPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.PricesView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.TrimInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.TrimView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff-only prices (one per garment, one per canvas) and trims. Protected by the /api/v1/admin/** rule in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/admin/catalogue")
public class AdminPricingController {

    private final PricingAdminService service;

    public AdminPricingController(PricingAdminService service) {
        this.service = service;
    }

    @GetMapping("/prices")
    PricesView prices() {
        return service.prices();
    }

    @PutMapping("/prices/garments/{garment}")
    GarmentPriceView updateGarment(@PathVariable Garment garment, @Valid @RequestBody GarmentPriceInput in) {
        return service.updateGarment(garment, in);
    }

    @PutMapping("/prices/canvases/{construction}")
    CanvasPriceView updateCanvas(@PathVariable Construction construction, @Valid @RequestBody CanvasPriceInput in) {
        return service.updateCanvas(construction, in);
    }

    @GetMapping("/trims")
    List<TrimView> trims() {
        return service.listTrims();
    }

    @PostMapping("/trims")
    @ResponseStatus(HttpStatus.CREATED)
    TrimView createTrim(@Valid @RequestBody TrimInput in) {
        return service.createTrim(in);
    }

    @PutMapping("/trims/{id}")
    TrimView updateTrim(@PathVariable UUID id, @Valid @RequestBody TrimInput in) {
        return service.updateTrim(id, in);
    }

    @DeleteMapping("/trims/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteTrim(@PathVariable UUID id) {
        service.deleteTrim(id);
    }
}
