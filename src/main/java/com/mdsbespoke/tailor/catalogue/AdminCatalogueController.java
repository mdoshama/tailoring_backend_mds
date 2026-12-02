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

/** Staff-only catalogue management. Protected by the /api/v1/admin/** rule in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/admin/catalogue")
public class AdminCatalogueController {

    private final CatalogueAdminService service;

    public AdminCatalogueController(CatalogueAdminService service) {
        this.service = service;
    }

    @GetMapping("/brands")
    List<BrandView> brands() {
        return service.listBrands();
    }

    @PostMapping("/brands")
    @ResponseStatus(HttpStatus.CREATED)
    BrandView createBrand(@Valid @RequestBody BrandInput in) {
        return service.createBrand(in);
    }

    @PutMapping("/brands/{id}")
    BrandView updateBrand(@PathVariable UUID id, @Valid @RequestBody BrandInput in) {
        return service.updateBrand(id, in);
    }

    @DeleteMapping("/brands/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBrand(@PathVariable UUID id) {
        service.deleteBrand(id);
    }

    @GetMapping("/fabrics")
    List<FabricView> fabrics() {
        return service.listFabrics();
    }

    @PostMapping("/fabrics")
    @ResponseStatus(HttpStatus.CREATED)
    FabricView createFabric(@Valid @RequestBody FabricInput in) {
        return service.createFabric(in);
    }

    @PutMapping("/fabrics/{id}")
    FabricView updateFabric(@PathVariable UUID id, @Valid @RequestBody FabricInput in) {
        return service.updateFabric(id, in);
    }

    @DeleteMapping("/fabrics/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteFabric(@PathVariable UUID id) {
        service.deleteFabric(id);
    }

    @GetMapping("/linings")
    List<LiningView> linings() {
        return service.listLinings();
    }

    @PostMapping("/linings")
    @ResponseStatus(HttpStatus.CREATED)
    LiningView createLining(@Valid @RequestBody LiningInput in) {
        return service.createLining(in);
    }

    @PutMapping("/linings/{id}")
    LiningView updateLining(@PathVariable UUID id, @Valid @RequestBody LiningInput in) {
        return service.updateLining(id, in);
    }

    @DeleteMapping("/linings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteLining(@PathVariable UUID id) {
        service.deleteLining(id);
    }

    @GetMapping("/buttons")
    List<ButtonView> buttons() {
        return service.listButtons();
    }

    @PostMapping("/buttons")
    @ResponseStatus(HttpStatus.CREATED)
    ButtonView createButton(@Valid @RequestBody ButtonInput in) {
        return service.createButton(in);
    }

    @PutMapping("/buttons/{id}")
    ButtonView updateButton(@PathVariable UUID id, @Valid @RequestBody ButtonInput in) {
        return service.updateButton(id, in);
    }

    @DeleteMapping("/buttons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteButton(@PathVariable UUID id) {
        service.deleteButton(id);
    }

    @GetMapping("/measurements")
    List<MeasurementDefView> measurements() {
        return service.listMeasurements();
    }

    @PostMapping("/measurements")
    @ResponseStatus(HttpStatus.CREATED)
    MeasurementDefView createMeasurement(@Valid @RequestBody MeasurementDefInput in) {
        return service.createMeasurement(in);
    }

    @PutMapping("/measurements/{id}")
    MeasurementDefView updateMeasurement(@PathVariable UUID id, @Valid @RequestBody MeasurementDefInput in) {
        return service.updateMeasurement(id, in);
    }

    @DeleteMapping("/measurements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteMeasurement(@PathVariable UUID id) {
        service.deleteMeasurement(id);
    }
}
