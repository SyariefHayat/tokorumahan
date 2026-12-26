package com.tokorumahan.api.inventory.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataStockAdjustmentJpaRepository
        extends JpaRepository<StockAdjustmentEntity, Long>, JpaSpecificationExecutor<StockAdjustmentEntity> {}
