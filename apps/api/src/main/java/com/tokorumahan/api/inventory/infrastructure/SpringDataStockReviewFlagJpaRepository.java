package com.tokorumahan.api.inventory.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataStockReviewFlagJpaRepository
        extends JpaRepository<StockReviewFlagEntity, Long>, JpaSpecificationExecutor<StockReviewFlagEntity> {}
