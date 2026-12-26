package com.tokorumahan.api.purchasing.infrastructure;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataStockPurchaseJpaRepository
        extends JpaRepository<StockPurchaseEntity, Long>, JpaSpecificationExecutor<StockPurchaseEntity> {

    Optional<StockPurchaseEntity> findByClientUuid(UUID clientUuid);

    @Query("""
            SELECT COALESCE(SUM(p.totalCost), 0)
            FROM StockPurchaseEntity p
            WHERE (:unitId IS NULL OR p.businessUnitId = :unitId)
              AND (:fromDate IS NULL OR p.purchaseDate >= :fromDate)
              AND (:toDate IS NULL OR p.purchaseDate <= :toDate)
            """)
    long sumTotalCost(
            @Param("unitId") UUID businessUnitId,
            @Param("fromDate") LocalDate from,
            @Param("toDate") LocalDate to);
}
