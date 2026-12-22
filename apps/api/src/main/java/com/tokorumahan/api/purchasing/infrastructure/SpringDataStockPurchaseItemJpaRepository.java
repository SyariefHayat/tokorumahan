package com.tokorumahan.api.purchasing.infrastructure;

import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataStockPurchaseItemJpaRepository
        extends JpaRepository<StockPurchaseItemEntity, Long> {

    List<StockPurchaseItemEntity> findByPurchaseIdOrderByIdAsc(Long purchaseId);

    List<StockPurchaseItemEntity> findByPurchaseIdInOrderByPurchaseIdAscIdAsc(Collection<Long> purchaseIds);

    Page<StockPurchaseItemEntity> findByProductIdOrderByIdDesc(Long productId, Pageable pageable);
}
