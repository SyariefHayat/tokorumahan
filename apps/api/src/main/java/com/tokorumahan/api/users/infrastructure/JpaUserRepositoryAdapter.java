package com.tokorumahan.api.users.infrastructure;

import com.tokorumahan.api.users.FailedLoginResult;
import com.tokorumahan.api.users.UserAuthRecord;
import com.tokorumahan.api.users.domain.BootstrapAlreadyCompletedException;
import com.tokorumahan.api.users.domain.UserAccount;
import com.tokorumahan.api.users.domain.UserRepository;
import com.tokorumahan.api.users.domain.UserRole;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaUserRepositoryAdapter implements UserRepository {

    private final SpringDataUserJpaRepository userJpaRepository;
    private final SpringDataOwnerBootstrapStateJpaRepository bootstrapStateJpaRepository;
    private final EntityManager entityManager;

    public JpaUserRepositoryAdapter(
            SpringDataUserJpaRepository userJpaRepository,
            SpringDataOwnerBootstrapStateJpaRepository bootstrapStateJpaRepository,
            EntityManager entityManager) {
        this.userJpaRepository = userJpaRepository;
        this.bootstrapStateJpaRepository = bootstrapStateJpaRepository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBootstrapCompleted() {
        return bootstrapStateJpaRepository.existsById(OwnerBootstrapStateEntity.SINGLETON_ID);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsAnyUser() {
        return userJpaRepository.count() > 0;
    }

    @Override
    @Transactional
    public UserAccount saveInitialOwnerAtomically(UserAccount owner) {
        if (bootstrapStateJpaRepository.existsById(OwnerBootstrapStateEntity.SINGLETON_ID)
                || userJpaRepository.count() > 0) {
            throw new BootstrapAlreadyCompletedException();
        }

        Instant now = Instant.now();
        UserEntity userEntity = new UserEntity(
                owner.username(),
                owner.fullName(),
                owner.role().value(),
                owner.pinHash(),
                owner.active(),
                now);

        UserEntity savedUser = userJpaRepository.saveAndFlush(userEntity);

        OwnerBootstrapStateEntity stateEntity = new OwnerBootstrapStateEntity(savedUser.getId(), now);
        entityManager.persist(stateEntity);
        entityManager.flush();

        return UserAccount.restore(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getFullName(),
                UserRole.fromValue(savedUser.getRole()),
                savedUser.getPinHash(),
                savedUser.isActive());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthRecord> findAuthRecordByUsername(String username) {
        return userJpaRepository.findByUsernameIgnoreCase(username).map(JpaUserRepositoryAdapter::toAuthRecord);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthRecord> findAuthRecordById(long userId) {
        return userJpaRepository.findById(userId).map(JpaUserRepositoryAdapter::toAuthRecord);
    }

    @Override
    @Transactional
    public FailedLoginResult recordFailedLogin(long userId, Instant now, int maxFailures, Duration lockDuration) {
        UserEntity entity = userJpaRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Pengguna tidak ditemukan: " + userId));
        entity.recordFailedLogin(now, maxFailures, lockDuration);
        userJpaRepository.saveAndFlush(entity);
        return new FailedLoginResult(entity.getFailedLoginCount(), entity.getLockedUntil());
    }

    @Override
    @Transactional
    public void resetLoginFailures(long userId, Instant now) {
        userJpaRepository.findById(userId).ifPresent(entity -> {
            if (entity.getFailedLoginCount() > 0 || entity.getLockedUntil() != null) {
                entity.resetLoginFailures(now);
                userJpaRepository.saveAndFlush(entity);
            }
        });
    }

    private static UserAuthRecord toAuthRecord(UserEntity entity) {
        return new UserAuthRecord(
                entity.getId(),
                entity.getUsername(),
                entity.getFullName(),
                entity.getRole(),
                entity.getPinHash(),
                entity.isActive(),
                entity.getFailedLoginCount(),
                entity.getLockedUntil());
    }
}
