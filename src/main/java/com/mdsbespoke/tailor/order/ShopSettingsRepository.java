package com.mdsbespoke.tailor.order;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopSettingsRepository extends JpaRepository<ShopSettings, UUID> {

    /** The one row of settings. */
    Optional<ShopSettings> findFirstByOrderByCreatedAtAsc();
}
