package com.tokorumahan.api.auth.infrastructure;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataUserSessionJpaRepository extends JpaRepository<UserSessionEntity, Long> {

    Optional<UserSessionEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE UserSessionEntity s SET s.revokedAt = :revokedAt WHERE s.userId = :userId AND s.revokedAt IS NULL")
    void revokeAllActiveByUserId(@Param("userId") long userId, @Param("revokedAt") Instant revokedAt);
}
