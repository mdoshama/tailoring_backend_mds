package com.mdsbespoke.tailor.home;

import com.mdsbespoke.tailor.home.HomeDtos.HomeView;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The home page as customers see it. */
@RestController
@RequestMapping("/api/v1/public/home")
public class PublicHomeController {

    private final HomeService service;

    public PublicHomeController(HomeService service) {
        this.service = service;
    }

    /** Held for a minute by browsers, so a busy day does not ask the database for every visit. */
    @GetMapping
    ResponseEntity<HomeView> home() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic())
                .body(new HomeView(service.listPublic()));
    }
}
