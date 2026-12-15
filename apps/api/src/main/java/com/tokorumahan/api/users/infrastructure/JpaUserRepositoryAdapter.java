package com.tokorumahan.api.users.infrastructure;

import com.tokorumahan.api.users.domain.BootstrapAlreadyCompletedException;
import com.tokorumahan.api.users.domain.UserAccount;
import com.tokorumahan.api.users.domain.UserRepository;
import com.tokorumahan.api.users.domain.UserRole;
import jakarta.persistence.EntityManager;
import java.time.Instant;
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
}
