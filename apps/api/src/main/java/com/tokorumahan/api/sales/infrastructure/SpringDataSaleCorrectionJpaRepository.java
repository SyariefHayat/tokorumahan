package com.tokorumahan.api.sales.infrastructure;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataSaleCorrectionJpaRepository extends JpaRepository<SaleCorrectionEntity, Long> {

    List<SaleCorrectionEntity> findBySaleIdOrderByIdAsc(long saleId);

    @Query("""
            SELECT c.saleId, COUNT(c)
            FROM SaleCorrectionEntity c
            WHERE c.saleId IN :saleIds
            GROUP BY c.saleId
            """)
    List<Object[]> countBySaleIdIn(@Param("saleIds") Collection<Long> saleIds);
}
