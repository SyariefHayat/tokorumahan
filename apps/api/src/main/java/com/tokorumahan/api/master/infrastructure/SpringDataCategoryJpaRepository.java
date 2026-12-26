package com.tokorumahan.api.master.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataCategoryJpaRepository extends JpaRepository<CategoryEntity, Long> {

    List<CategoryEntity> findAllByOrderByBusinessUnitIdAscNameAsc();

    List<CategoryEntity> findAllByActiveTrueOrderByBusinessUnitIdAscNameAsc();

    List<CategoryEntity> findAllByBusinessUnitIdOrderByNameAsc(UUID businessUnitId);

    List<CategoryEntity> findAllByBusinessUnitIdAndActiveTrueOrderByNameAsc(UUID businessUnitId);

    @Query("""
            SELECT COUNT(c) > 0
            FROM CategoryEntity c
            WHERE c.businessUnitId = :businessUnitId
              AND LOWER(TRIM(c.name)) = LOWER(TRIM(:name))
              AND (:excludeId IS NULL OR c.id <> :excludeId)
            """)
    boolean existsDuplicateName(
            @Param("businessUnitId") UUID businessUnitId,
            @Param("name") String name,
            @Param("excludeId") Long excludeId);
}
