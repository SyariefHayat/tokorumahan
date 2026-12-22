package com.tokorumahan.api.auth.domain;

import java.time.Instant;
import java.util.Optional;

/** Port persistensi sesi pengguna. */
public interface SessionRepository {

    UserSession createSession(UserSession session);

    Optional<UserSession> findByTokenHash(String tokenHash);

    void touchLastActivity(long sessionId, Instant now);

    void rotateTokenAndUnlock(long sessionId, String newTokenHash, Instant now, Instant newExpiresAt);

    void revokeSession(long sessionId, Instant revokedAt);

    void revokeAllActiveByUserId(long userId, Instant revokedAt);
}
