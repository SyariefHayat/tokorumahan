package com.tokorumahan.api.products.infrastructure;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataProductJpaRepository extends JpaRepository<ProductEntity, Long> {

    @Query("""
            SELECT p FROM ProductEntity p
            WHERE (:businessUnitId IS NULL OR p.businessUnitId = :businessUnitId)
              AND (:categoryId IS NULL OR p.categoryId = :categoryId)
              AND (:active IS NULL OR p.active = :active)
              AND (:barcode IS NULL OR LOWER(p.barcode) = LOWER(:barcode))
              AND (:query IS NULL
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(p.code, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(p.barcode, '')) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY p.businessUnitId ASC, p.name ASC
            """)
    Page<ProductEntity> search(
            @Param("businessUnitId") UUID businessUnitId,
            @Param("query") String query,
            @Param("categoryId") Long categoryId,
            @Param("barcode") String barcode,
            @Param("active") Boolean active,
            Pageable pageable);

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
