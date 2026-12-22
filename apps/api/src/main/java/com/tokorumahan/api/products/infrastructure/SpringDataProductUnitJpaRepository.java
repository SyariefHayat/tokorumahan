package com.tokorumahan.api.products.infrastructure;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProductUnitJpaRepository extends JpaRepository<ProductUnitEntity, Long> {

    List<ProductUnitEntity> findAllByProductIdOrderByUnitNameAsc(long productId);

    List<ProductUnitEntity> findAllByProductIdInOrderByUnitNameAsc(Collection<Long> productIds);

    void deleteAllByProductId(long productId);
}
