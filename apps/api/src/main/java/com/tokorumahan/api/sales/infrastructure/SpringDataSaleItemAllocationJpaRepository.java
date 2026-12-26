package com.tokorumahan.api.sales.infrastructure;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSaleItemAllocationJpaRepository extends JpaRepository<SaleItemAllocationEntity, Long> {

    List<SaleItemAllocationEntity> findBySaleItemIdInOrderBySaleItemIdAscIdAsc(Collection<Long> saleItemIds);
}
