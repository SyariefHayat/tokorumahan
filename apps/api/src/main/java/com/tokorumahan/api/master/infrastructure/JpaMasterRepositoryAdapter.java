package com.tokorumahan.api.master.infrastructure;

import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.master.domain.BusinessUnit;
import com.tokorumahan.api.master.domain.Category;
import com.tokorumahan.api.master.domain.CategoryNotFoundException;
import com.tokorumahan.api.master.domain.MasterRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaMasterRepositoryAdapter implements MasterRepository {

    private final SpringDataBusinessUnitJpaRepository businessUnitRepository;
    private final SpringDataCategoryJpaRepository categoryRepository;

    public JpaMasterRepositoryAdapter(
            SpringDataBusinessUnitJpaRepository businessUnitRepository,
            SpringDataCategoryJpaRepository categoryRepository) {
        this.businessUnitRepository = businessUnitRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusinessUnit> findAllBusinessUnits() {
        return businessUnitRepository.findAllByOrderByIdAsc().stream()
                .map(JpaMasterRepositoryAdapter::toUnitDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BusinessUnit> findBusinessUnitById(UUID id) {
        return businessUnitRepository.findById(id).map(JpaMasterRepositoryAdapter::toUnitDomain);
    }

    @Override
    @Transactional
    public BusinessUnit updateBusinessUnit(UUID id, String name, boolean active, long actorUserId, Instant now) {
        BusinessUnitEntity entity = businessUnitRepository.findById(id)
                .orElseThrow(() -> new BusinessUnitNotFoundException(id));
        entity.updateDisplay(name, active, actorUserId, now);
        return toUnitDomain(businessUnitRepository.saveAndFlush(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> findCategories(UUID businessUnitId, boolean activeOnly) {
        List<CategoryEntity> entities;
        if (businessUnitId != null) {
            entities = activeOnly
                    ? categoryRepository.findAllByBusinessUnitIdAndActiveTrueOrderByNameAsc(businessUnitId)
                    : categoryRepository.findAllByBusinessUnitIdOrderByNameAsc(businessUnitId);
        } else {
            entities = activeOnly
                    ? categoryRepository.findAllByActiveTrueOrderByBusinessUnitIdAscNameAsc()
                    : categoryRepository.findAllByOrderByBusinessUnitIdAscNameAsc();
        }
        return entities.stream().map(JpaMasterRepositoryAdapter::toCategoryDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Category> findCategoryById(long id) {
        return categoryRepository.findById(id).map(JpaMasterRepositoryAdapter::toCategoryDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsCategoryByUnitAndNameIgnoreCase(
            UUID businessUnitId,
            String normalizedName,
            Long excludeCategoryId) {
        return categoryRepository.existsDuplicateName(businessUnitId, normalizedName, excludeCategoryId);
    }

    @Override
    @Transactional
    public Category createCategory(UUID businessUnitId, String name, long actorUserId, Instant now) {
        CategoryEntity entity = new CategoryEntity(businessUnitId, name, actorUserId, now);
        return toCategoryDomain(categoryRepository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public Category updateCategory(long id, String name, boolean active, long actorUserId, Instant now) {
        CategoryEntity entity = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
        entity.update(name, active, actorUserId, now);
        return toCategoryDomain(categoryRepository.saveAndFlush(entity));
    }

    private static BusinessUnit toUnitDomain(BusinessUnitEntity entity) {
        return new BusinessUnit(entity.getId(), entity.getCode(), entity.getName(), entity.isActive());
    }

    private static Category toCategoryDomain(CategoryEntity entity) {
        return new Category(entity.getId(), entity.getBusinessUnitId(), entity.getName(), entity.isActive());
    }
}
