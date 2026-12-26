package com.tokorumahan.api.master.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi unit usaha dan kategori milik modul MST. */
public interface MasterRepository {

    List<BusinessUnit> findAllBusinessUnits();

    Optional<BusinessUnit> findBusinessUnitById(UUID id);

    BusinessUnit updateBusinessUnit(UUID id, String name, boolean active, long actorUserId, Instant now);

    List<Category> findCategories(UUID businessUnitId, boolean activeOnly);

    Optional<Category> findCategoryById(long id);

    boolean existsCategoryByUnitAndNameIgnoreCase(UUID businessUnitId, String normalizedName, Long excludeCategoryId);

    Category createCategory(UUID businessUnitId, String name, long actorUserId, Instant now);

    Category updateCategory(long id, String name, boolean active, long actorUserId, Instant now);
}
