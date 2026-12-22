package com.mdsbespoke.tailor.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

    Optional<AuthSession> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update AuthSession s set s.lastSeenAt = :now where s.id = :id")
    void touch(@Param("id") UUID id, @Param("now") Instant now);

    @Modifying
    @Query("delete from AuthSession s where s.tokenHash = :hash")
    void deleteByHash(@Param("hash") String hash);

    /** Every session of one person, except (when given) the one they are using now. */
    @Modifying
    @Query("delete from AuthSession s where s.kind = :kind and s.subjectId = :subject and (:keep is null or s.tokenHash <> :keep)")
    int deleteOthers(@Param("kind") SessionKind kind, @Param("subject") UUID subject, @Param("keep") String keepHash);

    /** Sessions of one kind that have been idle too long, or have lasted too long. */
    @Modifying
    @Query("delete from AuthSession s where s.kind = :kind and (s.lastSeenAt < :idleBefore or s.createdAt < :createdBefore)")
    int deleteEnded(@Param("kind") SessionKind kind, @Param("idleBefore") Instant idleBefore, @Param("createdBefore") Instant createdBefore);
}
