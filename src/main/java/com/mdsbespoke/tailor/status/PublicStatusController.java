package com.mdsbespoke.tailor.status;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lightweight endpoint the frontend uses to confirm the API is reachable. */
@RestController
@RequestMapping("/api/v1/public")
public class PublicStatusController {

    @GetMapping("/status")
    Map<String, String> status() {
        return Map.of("status", "ok");
    }
}
