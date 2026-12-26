package com.tokorumahan.api.finance.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataCashTransferJpaRepository
        extends JpaRepository<CashTransferEntity, Long>, JpaSpecificationExecutor<CashTransferEntity> {

    Optional<CashTransferEntity> findByClientUuid(UUID clientUuid);
}
