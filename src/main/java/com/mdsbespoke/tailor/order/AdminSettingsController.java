package com.mdsbespoke.tailor.order;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only checkout settings. Protected by the /api/v1/admin/** rule in SecurityConfig (ADMIN role). */
@RestController
@RequestMapping("/api/v1/admin/settings/checkout")
public class AdminSettingsController {

    private final CheckoutSettings settings;

    public AdminSettingsController(CheckoutSettings settings) {
        this.settings = settings;
    }

    @GetMapping
    CheckoutSettings.View get() {
        return settings.view();
    }

    @PutMapping
    CheckoutSettings.View update(@Valid @RequestBody CheckoutSettings.Input in) {
        return settings.update(in);
    }
}
