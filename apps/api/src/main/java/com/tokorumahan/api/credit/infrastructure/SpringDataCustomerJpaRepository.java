package com.tokorumahan.api.credit.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataCustomerJpaRepository
        extends JpaRepository<CustomerEntity, Long>, JpaSpecificationExecutor<CustomerEntity> {}
