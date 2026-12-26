package com.tokorumahan.api.inventory.infrastructure;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataInventoryBatchJpaRepository extends JpaRepository<InventoryBatchEntity, Long> {

    List<InventoryBatchEntity> findByProductIdOrderByReceivedAtAscIdAsc(Long productId);

    @Query("""
            SELECT b FROM InventoryBatchEntity b
            WHERE b.productId = :productId AND b.remainingQty > 0
            ORDER BY b.receivedAt ASC, b.id ASC
            """)
    List<InventoryBatchEntity> findRemainingByProductId(@Param("productId") Long productId);

    @Query("""
            SELECT b FROM InventoryBatchEntity b
            WHERE b.businessUnitId = :unitId AND b.productId = :productId
              AND b.deficit = false AND b.remainingQty > 0
            ORDER BY b.receivedAt ASC, b.id ASC
            """)
    List<InventoryBatchEntity> findAvailableNormalBatches(
            @Param("unitId") UUID businessUnitId,
            @Param("productId") Long productId);

    @Query("""
            SELECT b.productId, COALESCE(SUM(b.remainingQty), 0)
            FROM InventoryBatchEntity b
            WHERE b.productId IN :productIds
            GROUP BY b.productId
            """)
    List<Object[]> sumRemainingByProductIds(@Param("productIds") Collection<Long> productIds);

    @Query("""
            SELECT COALESCE(SUM(b.remainingQty), 0)
            FROM InventoryBatchEntity b
            WHERE b.businessUnitId = :unitId AND b.productId = :productId
            """)
    BigDecimal sumRemainingForProduct(
            @Param("unitId") UUID businessUnitId,
            @Param("productId") Long productId);
}
