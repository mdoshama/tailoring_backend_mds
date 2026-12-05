package com.mdsbespoke.tailor.media;

import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One uploaded image. The picture itself is never in the database: it is kept in Cloudinary
 * (then {@link #cloudPublicId} says where), or, when Cloudinary is not set up, as two JPEG files
 * in the uploads folder.
 */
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

    /** The photo's name in Cloudinary; null while it is kept in the uploads folder. */
    @Column(name = "cloud_public_id", length = 200)
    private String cloudPublicId;

    /** The version Cloudinary gave the upload; part of the photo's address. */
    @Column(name = "cloud_version")
    private Long cloudVersion;

    public Media(String sha256, int width, int height, long sizeBytes, long thumbSizeBytes) {
        this.sha256 = sha256;
        this.width = width;
        this.height = height;
        this.sizeBytes = sizeBytes;
        this.thumbSizeBytes = thumbSizeBytes;
    }

    public boolean inCloud() {
        return cloudPublicId != null && cloudVersion != null;
    }

    void movedToCloud(String publicId, long version) {
        this.cloudPublicId = publicId;
        this.cloudVersion = version;
    }
}
