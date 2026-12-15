package com.tokorumahan.api.auth.infrastructure;

import com.tokorumahan.api.auth.domain.SessionRepository;
import com.tokorumahan.api.auth.domain.UserSession;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaSessionRepositoryAdapter implements SessionRepository {

    private final SpringDataUserSessionJpaRepository sessionJpaRepository;

    public JpaSessionRepositoryAdapter(SpringDataUserSessionJpaRepository sessionJpaRepository) {
        this.sessionJpaRepository = sessionJpaRepository;
    }

    @Override
    @Transactional
    public UserSession createSession(UserSession session) {
        UserSessionEntity entity = new UserSessionEntity(
                session.userId(),
                session.tokenHash(),
                session.deviceId(),
                session.deviceLabel(),
                session.lastActivityAt(),
                session.expiresAt(),
                session.createdAt());
        UserSessionEntity saved = sessionJpaRepository.saveAndFlush(entity);
        return toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSession> findByTokenHash(String tokenHash) {
        return sessionJpaRepository.findByTokenHash(tokenHash).map(JpaSessionRepositoryAdapter::toDomain);
    }

    @Override
    @Transactional
    public void touchLastActivity(long sessionId, Instant now) {
        sessionJpaRepository.findById(sessionId).ifPresent(entity -> {
            entity.touchLastActivity(now);
            sessionJpaRepository.saveAndFlush(entity);
        });
    }

    @Override
    @Transactional
    public void rotateTokenAndUnlock(long sessionId, String newTokenHash, Instant now, Instant newExpiresAt) {
        UserSessionEntity entity = sessionJpaRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalStateException("Sesi tidak ditemukan: " + sessionId));
        entity.rotateTokenAndUnlock(newTokenHash, now, newExpiresAt);
        sessionJpaRepository.saveAndFlush(entity);
    }

    @Override
    @Transactional
    public void revokeSession(long sessionId, Instant revokedAt) {
        sessionJpaRepository.findById(sessionId).ifPresent(entity -> {
            entity.revoke(revokedAt);
            sessionJpaRepository.saveAndFlush(entity);
        });
    }

    @Override
    @Transactional
    public void revokeAllActiveByUserId(long userId, Instant revokedAt) {
        sessionJpaRepository.revokeAllActiveByUserId(userId, revokedAt);
    }

    private static UserSession toDomain(UserSessionEntity entity) {
        return new UserSession(
                entity.getId(),
                entity.getUserId(),
                entity.getTokenHash(),
                entity.getDeviceId(),
                entity.getDeviceLabel(),
                entity.getLastActivityAt(),
                entity.getExpiresAt(),
                entity.getRevokedAt(),
                entity.getCreatedAt());
    }
}
