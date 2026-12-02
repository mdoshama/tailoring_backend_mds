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
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores uploaded pictures. File names are server-generated UUIDs, so a user-supplied name or path
 * is never used on disk. Swap this class for an object-storage version when the shop goes live.
 */
@Service
public class MediaService {

    private static final Logger log = LoggerFactory.getLogger(MediaService.class);

    private final MediaRepository repository;
    private final Path root;

    public MediaService(MediaRepository repository, AppProperties properties) {
        this.repository = repository;
        this.root = Path.of(properties.media().directory()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create media directory " + root, e);
        }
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

    /** Removes the record and its files. Safe to call for an id that is already gone. */
    @Transactional
    public void delete(UUID id) {
        if (id == null) {
            return;
        }
        repository.deleteById(id);
        deleteFiles(id);
    }

    public Optional<Resource> load(UUID id, boolean thumb) {
        Path file = path(id, thumb);
        return Files.isReadable(file) ? Optional.of(new FileSystemResource(file)) : Optional.empty();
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
