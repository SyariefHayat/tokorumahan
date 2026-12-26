package com.tokorumahan.api.finance.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataCashTransactionJpaRepository
        extends JpaRepository<CashTransactionEntity, Long>, JpaSpecificationExecutor<CashTransactionEntity> {}
