package com.mdsbespoke.tailor.media;

import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * At start-up, once Cloudinary is set up, sends it any photo that is still only in the uploads folder,
 * so photos added before Cloudinary was switched on end up in the same place as new ones.
 * A photo that fails is left as it is (still served from the folder) and tried again at the next start.
 */
@Component
class MediaCloudMove implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MediaCloudMove.class);

    private final MediaRepository repository;
    private final MediaService media;
    private final CloudinaryClient cloud;

    MediaCloudMove(MediaRepository repository, MediaService media, CloudinaryClient cloud) {
        this.repository = repository;
        this.media = media;
        this.cloud = cloud;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!cloud.configured()) {
            return;
        }
        List<UUID> waiting = repository.findByCloudPublicIdIsNull().stream().map(Media::getId).toList();
        int moved = 0;
        for (UUID id : waiting) {
            try {
                if (media.moveToCloud(id)) {
                    moved++;
                }
            } catch (RuntimeException e) {
                log.warn("Photo {} could not be moved to Cloudinary; it is still served from the uploads folder", id);
            }
        }
        if (!waiting.isEmpty()) {
            log.info("Moved {} of {} photos from the uploads folder to Cloudinary", moved, waiting.size());
        }
    }
}
