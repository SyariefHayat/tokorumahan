package com.tokorumahan.api.finance.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataOwnerWithdrawalJpaRepository
        extends JpaRepository<OwnerWithdrawalEntity, Long>, JpaSpecificationExecutor<OwnerWithdrawalEntity> {

    Optional<OwnerWithdrawalEntity> findByClientUuid(UUID clientUuid);
}
