package com.mdsbespoke.tailor.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One signed-in browser. The browser's cookie holds a random token; this row holds only the token's hash.
 * Deliberately not a BaseEntity: "last seen" is written by many requests at once, so it is updated with a plain
 * UPDATE and there is no version column to collide on.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "auth_session")
public class AuthSession {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "token_hash", nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 16)
    private SessionKind kind;

    /** The staff account or the customer, by kind. */
    @Column(name = "subject_id", nullable = false, updatable = false)
    private UUID subjectId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    @Column(name = "user_agent", updatable = false, length = 255)
    private String userAgent;

    @Column(name = "ip_address", updatable = false, length = 64)
    private String ipAddress;

    AuthSession(String tokenHash, SessionKind kind, UUID subjectId, Instant now, String userAgent, String ipAddress) {
        this.id = UUID.randomUUID();
        this.tokenHash = tokenHash;
        this.kind = kind;
        this.subjectId = subjectId;
        this.createdAt = now;
        this.lastSeenAt = now;
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
    }
}
