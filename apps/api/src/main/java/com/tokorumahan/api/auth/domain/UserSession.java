package com.tokorumahan.api.auth.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Representasi domain sesi server pengguna.
 * {@link #toString()} tidak mencetak {@code tokenHash} (CON-11).
 */
public final class UserSession {

    private final Long id;
    private final long userId;
    private final String tokenHash;
    private final String deviceId;
    private final String deviceLabel;
    private final Instant lastActivityAt;
    private final Instant expiresAt;
    private final Instant revokedAt;
    private final Instant createdAt;

    public UserSession(
            Long id,
            long userId,
            String tokenHash,
            String deviceId,
            String deviceLabel,
            Instant lastActivityAt,
            Instant expiresAt,
            Instant revokedAt,
            Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash");
        this.deviceId = Objects.requireNonNull(deviceId, "deviceId");
        this.deviceLabel = deviceLabel;
        this.lastActivityAt = Objects.requireNonNull(lastActivityAt, "lastActivityAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.revokedAt = revokedAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public Long id() {
        return id;
    }

    public long userId() {
        return userId;
    }

    public String tokenHash() {
        return tokenHash;
    }

    public String deviceId() {
        return deviceId;
    }

    public String deviceLabel() {
        return deviceLabel;
    }

    public Instant lastActivityAt() {
        return lastActivityAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public Instant revokedAt() {
        return revokedAt;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpiredAt(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public boolean isIdleLockedAt(Instant now, Duration idleLockDuration) {
        return !now.isBefore(lastActivityAt.plus(idleLockDuration));
    }

    @Override
    public String toString() {
        return "UserSession{id=" + id
                + ", userId=" + userId
                + ", deviceId='" + deviceId + '\''
                + ", lastActivityAt=" + lastActivityAt
                + ", expiresAt=" + expiresAt
                + ", revoked=" + isRevoked()
                + '}';
    }
}
