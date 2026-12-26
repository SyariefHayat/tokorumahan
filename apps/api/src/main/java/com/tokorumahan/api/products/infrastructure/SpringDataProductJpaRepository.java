package com.tokorumahan.api.products.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataProductJpaRepository
        extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity> {

    @Query("""
            SELECT COUNT(p) > 0 FROM ProductEntity p
            WHERE p.businessUnitId = :businessUnitId
              AND LOWER(TRIM(p.name)) = LOWER(TRIM(:name))
              AND (:excludeId IS NULL OR p.id <> :excludeId)
            """)
    boolean existsDuplicateName(
            @Param("businessUnitId") UUID businessUnitId,
            @Param("name") String name,
            @Param("excludeId") Long excludeId);

    @Query("""
            SELECT COUNT(p) > 0 FROM ProductEntity p
            WHERE p.businessUnitId = :businessUnitId
              AND p.code IS NOT NULL
              AND LOWER(TRIM(p.code)) = LOWER(TRIM(:code))
              AND (:excludeId IS NULL OR p.id <> :excludeId)
            """)
    boolean existsDuplicateCode(
            @Param("businessUnitId") UUID businessUnitId,
            @Param("code") String code,
            @Param("excludeId") Long excludeId);

    @Query("""
            SELECT COUNT(p) > 0 FROM ProductEntity p
            WHERE p.businessUnitId = :businessUnitId
              AND p.barcode IS NOT NULL
              AND LOWER(TRIM(p.barcode)) = LOWER(TRIM(:barcode))
              AND (:excludeId IS NULL OR p.id <> :excludeId)
            """)
    boolean existsDuplicateBarcode(
            @Param("businessUnitId") UUID businessUnitId,
            @Param("barcode") String barcode,
            @Param("excludeId") Long excludeId);
}
