package com.mdsbespoke.tailor.media;

import com.mdsbespoke.tailor.config.AppProperties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores uploaded pictures. With Cloudinary set up, every new photo goes there and the site's picture
 * addresses send the browser straight to Cloudinary. Without it (a developer's machine), photos are
 * kept in the uploads folder. Names are server-generated UUIDs either way, so a user-supplied name or
 * path is never used. The database only ever holds a photo's size and where it is kept.
 */
@Service
public class MediaService {

    private static final Logger log = LoggerFactory.getLogger(MediaService.class);

    /** Where a picture is: a Cloudinary address to send the browser to, or a file to send back. */
    public record Location(String redirect, Resource file) {
    }

    private final MediaRepository repository;
    private final CloudinaryClient cloud;
    private final Path root;
    /** Cloudinary addresses already worked out, so showing a picture does not ask the database each time. */
    private final Map<UUID, CloudinaryClient.Stored> known = new ConcurrentHashMap<>();

    public MediaService(MediaRepository repository, CloudinaryClient cloud, AppProperties properties) {
        this.repository = repository;
        this.cloud = cloud;
        this.root = Path.of(properties.media().directory()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create media directory " + root, e);
        }
        log.info("Photos are stored in {}", cloud.configured() ? "Cloudinary, folder " + cloud.folder() : "the uploads folder " + root);
    }

    @Transactional
    public Media store(MultipartFile upload) {
        byte[] bytes;
        try {
            bytes = upload.getBytes();
        } catch (IOException e) {
            throw new InvalidImageException("The upload could not be read.");
        }
        ImageProcessor.Result result = ImageProcessor.process(bytes);
        Media media = repository.save(new Media(sha256(result.full()), result.width(), result.height(),
                result.full().length, result.thumb().length));
        if (cloud.configured()) {
            // A failure here throws, which also undoes the database row above.
            CloudinaryClient.Stored stored = cloud.upload(media.getId().toString(), result.full());
            media.movedToCloud(stored.publicId(), stored.version());
            return media;
        }
        try {
            write(path(media.getId(), false), result.full());
            write(path(media.getId(), true), result.thumb());
        } catch (IOException e) {
            deleteFiles(media.getId());
            throw new UncheckedIOException("Could not save the picture", e);
        }
        return media;
    }

    public boolean exists(UUID id) {
        return repository.existsById(id);
    }

    /** Removes the record and the picture, wherever it is kept. Safe to call for an id that is already gone. */
    @Transactional
    public void delete(UUID id) {
        if (id == null) {
            return;
        }
        known.remove(id);
        repository.findById(id).ifPresent(media -> {
            repository.delete(media);
            if (media.inCloud() && cloud.configured()) {
                try {
                    cloud.destroy(media.getCloudPublicId());
                } catch (MediaStoreException e) {
                    // The shop's data is already right; a stray photo in Cloudinary costs nothing to leave.
                    log.warn("Could not remove photo {} from Cloudinary", media.getCloudPublicId());
                }
            }
        });
        deleteFiles(id);
    }

    /** Where to find a picture; empty when there is no such picture. */
    @Transactional(readOnly = true)
    public Optional<Location> locate(UUID id, boolean thumb) {
        CloudinaryClient.Stored stored = known.get(id);
        if (stored == null && cloud.configured()) {
            stored = repository.findById(id).filter(Media::inCloud)
                    .map(m -> new CloudinaryClient.Stored(m.getCloudPublicId(), m.getCloudVersion())).orElse(null);
            if (stored != null) {
                known.put(id, stored);
            }
        }
        if (stored != null) {
            return Optional.of(new Location(cloud.url(stored, thumb), null));
        }
        Path file = path(id, thumb);
        return Files.isReadable(file) ? Optional.of(new Location(null, new FileSystemResource(file))) : Optional.empty();
    }

    /**
     * Moves one photo from the uploads folder to Cloudinary. The file is left where it is, as a spare copy.
     * Returns false when the photo is already there or its file is missing.
     */
    @Transactional
    public boolean moveToCloud(UUID id) {
        Media media = repository.findById(id).orElse(null);
        Path file = path(id, false);
        if (media == null || media.inCloud() || !cloud.configured() || !Files.isReadable(file)) {
            return false;
        }
        try {
            CloudinaryClient.Stored stored = cloud.upload(id.toString(), Files.readAllBytes(file));
            media.movedToCloud(stored.publicId(), stored.version());
            return true;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path path(UUID id, boolean thumb) {
        return root.resolve(id + (thumb ? "-thumb.jpg" : ".jpg"));
    }

    private void write(Path target, byte[] data) throws IOException {
        Path tmp = Files.createTempFile(root, "upload-", ".tmp");
        try {
            Files.write(tmp, data);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private void deleteFiles(UUID id) {
        try {
            Files.deleteIfExists(path(id, false));
            Files.deleteIfExists(path(id, true));
        } catch (IOException e) {
            log.warn("Could not delete files for media {}", id, e);
        }
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
