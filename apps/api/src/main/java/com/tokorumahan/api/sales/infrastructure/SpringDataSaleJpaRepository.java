package com.tokorumahan.api.sales.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataSaleJpaRepository
        extends JpaRepository<SaleEntity, Long>, JpaSpecificationExecutor<SaleEntity> {

    Optional<SaleEntity> findByClientUuid(UUID clientUuid);
}
