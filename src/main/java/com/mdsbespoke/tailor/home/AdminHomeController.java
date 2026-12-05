package com.mdsbespoke.tailor.home;

import com.mdsbespoke.tailor.home.HomeDtos.SectionInput;
import com.mdsbespoke.tailor.home.HomeDtos.SectionView;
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

/**
 * Admins write the customer home page here. It sits beside the catalogue so the staff screens manage it
 * the same way as cloths and buttons. Protected by the /api/v1/admin/** rule in SecurityConfig (admins only).
 */
@RestController
@RequestMapping("/api/v1/admin/catalogue/home")
public class AdminHomeController {

    private final HomeService service;

    public AdminHomeController(HomeService service) {
        this.service = service;
    }

    @GetMapping
    List<SectionView> list() {
        return service.listAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SectionView create(@Valid @RequestBody SectionInput in) {
        return service.create(in);
    }

    @PutMapping("/{id}")
    SectionView update(@PathVariable UUID id, @Valid @RequestBody SectionInput in) {
        return service.update(id, in);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
