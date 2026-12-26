package com.tokorumahan.api.sales.infrastructure;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSaleItemJpaRepository extends JpaRepository<SaleItemEntity, Long> {

    List<SaleItemEntity> findBySaleIdAndCurrentTrueOrderByIdAsc(long saleId);
}
