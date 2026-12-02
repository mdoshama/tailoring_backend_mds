package com.mdsbespoke.tailor.media;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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

    /** Public, cacheable. Ids are random UUIDs and a picture is never changed in place, so caching is safe. */
    @GetMapping(value = "/api/v1/public/media/{id}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<Resource> full(@PathVariable UUID id) {
        return serve(id, false);
    }

    @GetMapping(value = "/api/v1/public/media/{id}/thumb", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<Resource> thumb(@PathVariable UUID id) {
        return serve(id, true);
    }

    private ResponseEntity<Resource> serve(UUID id, boolean thumb) {
        return media.load(id, thumb)
                .map(resource -> ResponseEntity.ok()
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                        .contentType(MediaType.IMAGE_JPEG)
                        .body(resource))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
