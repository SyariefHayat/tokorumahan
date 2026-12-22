package com.tokorumahan.api.products.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProductPriceHistoryJpaRepository
        extends JpaRepository<ProductPriceHistoryEntity, Long> {

    Page<ProductPriceHistoryEntity> findAllByProductIdOrderByChangedAtDescIdDesc(
            long productId,
            Pageable pageable);
}
