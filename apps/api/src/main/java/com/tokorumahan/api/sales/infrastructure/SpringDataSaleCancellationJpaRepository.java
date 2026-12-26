package com.tokorumahan.api.sales.infrastructure;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSaleCancellationJpaRepository extends JpaRepository<SaleCancellationEntity, Long> {

    Optional<SaleCancellationEntity> findBySaleId(long saleId);
}
