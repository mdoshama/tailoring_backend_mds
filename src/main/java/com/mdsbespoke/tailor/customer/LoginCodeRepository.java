package com.mdsbespoke.tailor.customer;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginCodeRepository extends JpaRepository<LoginCode, UUID> {

    /** The newest code sent to this address. */
    Optional<LoginCode> findFirstByEmailOrderByCreatedAtDesc(String email);

    long deleteByEmail(String email);

    long deleteByExpiresAtBefore(Instant cutoff);
}
