package com.tokorumahan.api.sales.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSalePaymentJpaRepository extends JpaRepository<SalePaymentEntity, Long> {

    Optional<SalePaymentEntity> findBySaleId(long saleId);

    List<SalePaymentEntity> findBySaleIdIn(Collection<Long> saleIds);
}
