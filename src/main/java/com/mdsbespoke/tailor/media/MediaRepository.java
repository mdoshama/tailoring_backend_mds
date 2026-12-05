package com.mdsbespoke.tailor.media;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaRepository extends JpaRepository<Media, UUID> {

    /** Photos still kept in the uploads folder. */
    List<Media> findByCloudPublicIdIsNull();
}
