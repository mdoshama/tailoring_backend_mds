package com.mdsbespoke.tailor.media;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class MediaController {

    private final MediaService media;

    public MediaController(MediaService media) {
        this.media = media;
    }

    /** Staff upload. Returns the new picture's id, which the catalogue forms then attach to an item. */
    @PostMapping(value = "/api/v1/admin/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> upload(@RequestPart("file") MultipartFile file) {
        Media saved = media.store(file);
        return Map.of("id", saved.getId(), "width", saved.getWidth(), "height", saved.getHeight());
    }

    /**
     * Public, cacheable. A photo kept in Cloudinary is answered with a redirect to its Cloudinary address,
     * so the picture itself never passes through this server; one kept in the uploads folder is sent directly.
     * Ids are random UUIDs and a picture is never changed in place, so caching is safe.
     */
    @GetMapping("/api/v1/public/media/{id}")
    ResponseEntity<?> full(@PathVariable UUID id) {
        return serve(id, false);
    }

    @GetMapping("/api/v1/public/media/{id}/thumb")
    ResponseEntity<?> thumb(@PathVariable UUID id) {
        return serve(id, true);
    }

    private ResponseEntity<?> serve(UUID id, boolean thumb) {
        MediaService.Location where = media.locate(id, thumb).orElse(null);
        if (where == null) {
            return ResponseEntity.notFound().build();
        }
        if (where.redirect() != null) {
            // Kept for a day rather than for good: if photos are ever moved again, browsers catch up by themselves.
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(where.redirect()))
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic()).build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .contentType(MediaType.IMAGE_JPEG)
                .body(where.file());
    }
}
