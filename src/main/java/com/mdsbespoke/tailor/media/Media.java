package com.mdsbespoke.tailor.media;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Metadata for one uploaded image (a full-size JPEG and a thumbnail are stored on disk). */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "media")
public class Media extends BaseEntity {

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Column(name = "width", nullable = false)
    private int width;

    @Column(name = "height", nullable = false)
    private int height;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "thumb_size_bytes", nullable = false)
    private long thumbSizeBytes;

    public Media(String sha256, int width, int height, long sizeBytes, long thumbSizeBytes) {
        this.sha256 = sha256;
        this.width = width;
        this.height = height;
        this.sizeBytes = sizeBytes;
        this.thumbSizeBytes = thumbSizeBytes;
    }
}
