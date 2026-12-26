package com.tokorumahan.api.credit.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataReceivableJpaRepository
        extends JpaRepository<ReceivableEntity, Long>, JpaSpecificationExecutor<ReceivableEntity> {

    Optional<ReceivableEntity> findBySaleId(long saleId);

    @Query("""
            SELECT r FROM ReceivableEntity r
            WHERE r.customerId = :customerId
              AND r.status IN ('open', 'partial')
              AND r.remainingAmount > 0
            ORDER BY r.createdAt ASC, r.id ASC
            """)
    List<ReceivableEntity> findOpenByCustomerOldestFirst(@Param("customerId") long customerId);

    @Query("""
            SELECT r.customerId, r.businessUnitId, COALESCE(SUM(r.remainingAmount), 0)
            FROM ReceivableEntity r
            WHERE r.customerId IN :customerIds
              AND r.status IN ('open', 'partial')
              AND r.remainingAmount > 0
            GROUP BY r.customerId, r.businessUnitId
            ORDER BY r.businessUnitId ASC
            """)
    List<Object[]> sumOpenByCustomerIdsGroupedByUnit(@Param("customerIds") Collection<Long> customerIds);

    @Query("""
            SELECT COALESCE(SUM(r.remainingAmount), 0)
            FROM ReceivableEntity r
            WHERE r.customerId = :customerId
              AND r.status IN ('open', 'partial')
              AND r.remainingAmount > 0
            """)
    long sumOpenByCustomer(@Param("customerId") long customerId);

    @Query("""
            SELECT COALESCE(SUM(r.remainingAmount), 0)
            FROM ReceivableEntity r
            WHERE r.status IN ('open', 'partial')
              AND r.remainingAmount > 0
            """)
    long sumAllOpen();

    @Query("""
            SELECT COALESCE(SUM(r.remainingAmount), 0)
            FROM ReceivableEntity r
            WHERE r.businessUnitId = :unitId
              AND r.status IN ('open', 'partial')
              AND r.remainingAmount > 0
            """)
    long sumOpenByBusinessUnit(@Param("unitId") UUID businessUnitId);

    @Query("""
            SELECT r.businessUnitId, r.customerId, COUNT(r), COALESCE(SUM(r.remainingAmount), 0)
            FROM ReceivableEntity r
            WHERE r.status IN ('open', 'partial')
              AND r.remainingAmount > 0
            GROUP BY r.businessUnitId, r.customerId
            ORDER BY COALESCE(SUM(r.remainingAmount), 0) DESC, r.customerId ASC
            """)
    List<Object[]> summarizeAllOpenGrouped();

    @Query("""
            SELECT r.businessUnitId, r.customerId, COUNT(r), COALESCE(SUM(r.remainingAmount), 0)
            FROM ReceivableEntity r
            WHERE r.businessUnitId = :unitId
              AND r.status IN ('open', 'partial')
              AND r.remainingAmount > 0
            GROUP BY r.businessUnitId, r.customerId
            ORDER BY COALESCE(SUM(r.remainingAmount), 0) DESC, r.customerId ASC
            """)
    List<Object[]> summarizeOpenByUnitGrouped(@Param("unitId") UUID businessUnitId);
}
