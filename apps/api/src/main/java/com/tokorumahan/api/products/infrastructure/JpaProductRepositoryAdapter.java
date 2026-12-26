package com.tokorumahan.api.products.infrastructure;

import com.tokorumahan.api.products.ProductUnitDefinition;
import com.tokorumahan.api.products.domain.PageResult;
import com.tokorumahan.api.products.domain.PriceHistoryEntry;
import com.tokorumahan.api.products.domain.Product;
import com.tokorumahan.api.products.domain.ProductNotFoundException;
import com.tokorumahan.api.products.domain.ProductRepository;
import com.tokorumahan.api.products.domain.ProductSearchFilter;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaProductRepositoryAdapter implements ProductRepository {

    private final SpringDataProductJpaRepository productRepo;
    private final SpringDataProductUnitJpaRepository unitRepo;
    private final SpringDataProductPriceHistoryJpaRepository priceHistoryRepo;

    public JpaProductRepositoryAdapter(
            SpringDataProductJpaRepository productRepo,
            SpringDataProductUnitJpaRepository unitRepo,
            SpringDataProductPriceHistoryJpaRepository priceHistoryRepo) {
        this.productRepo = productRepo;
        this.unitRepo = unitRepo;
        this.priceHistoryRepo = priceHistoryRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Product> search(ProductSearchFilter filter) {
        Specification<ProductEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.businessUnitId() != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), filter.businessUnitId()));
            }
            if (filter.categoryId() != null) {
                predicates.add(cb.equal(root.get("categoryId"), filter.categoryId()));
            }
            if (filter.active() != null) {
                predicates.add(cb.equal(root.get("active"), filter.active()));
            }
            if (filter.barcode() != null && !filter.barcode().isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("barcode")),
                        filter.barcode().trim().toLowerCase(Locale.ROOT)));
            }
            if (filter.query() != null && !filter.query().isBlank()) {
                String pattern = "%" + filter.query().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("code"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("barcode"), "")), pattern)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ProductEntity> page = productRepo.findAll(
                spec,
                PageRequest.of(
                        filter.page() - 1,
                        filter.perPage(),
                        Sort.by(Sort.Order.asc("businessUnitId"), Sort.Order.asc("name"))));

        List<Long> ids = page.getContent().stream().map(ProductEntity::getId).toList();
        Map<Long, List<ProductUnitDefinition>> unitsByProduct = ids.isEmpty()
                ? Map.of()
                : unitRepo.findAllByProductIdInOrderByUnitNameAsc(ids).stream()
                        .collect(Collectors.groupingBy(
                                ProductUnitEntity::getProductId,
                                Collectors.mapping(
                                        u -> new ProductUnitDefinition(u.getUnitName(), u.getFactorToBase()),
                                        Collectors.toList())));

        List<Product> items = page.getContent().stream()
                .map(e -> toDomain(e, unitsByProduct.getOrDefault(e.getId(), List.of())))
                .toList();

        return new PageResult<>(items, filter.page(), filter.perPage(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findById(long productId) {
        return productRepo.findById(productId).map(entity -> {
            List<ProductUnitDefinition> units = unitRepo.findAllByProductIdOrderByUnitNameAsc(productId).stream()
                    .map(u -> new ProductUnitDefinition(u.getUnitName(), u.getFactorToBase()))
                    .toList();
            return toDomain(entity, units);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsDuplicateName(UUID businessUnitId, String name, Long excludeProductId) {
        return productRepo.existsDuplicateName(businessUnitId, name, excludeProductId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsDuplicateCode(UUID businessUnitId, String code, Long excludeProductId) {
        return productRepo.existsDuplicateCode(businessUnitId, code, excludeProductId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsDuplicateBarcode(UUID businessUnitId, String barcode, Long excludeProductId) {
        return productRepo.existsDuplicateBarcode(businessUnitId, barcode, excludeProductId);
    }

    @Override
    @Transactional
    public Product createProduct(Product product, long actorUserId, Instant now) {
        ProductEntity entity = new ProductEntity(
                product.businessUnitId(),
                product.categoryId(),
                product.code(),
                product.barcode(),
                product.name(),
                product.baseUnit(),
                product.minStock(),
                product.currentCostPrice(),
                product.currentSellingPrice(),
                product.active(),
                actorUserId,
                now);
        ProductEntity saved = productRepo.saveAndFlush(entity);
        List<ProductUnitDefinition> savedUnits = saveUnits(saved.getId(), product.units(), now);
        return toDomain(saved, savedUnits);
    }

    @Override
    @Transactional
    public Product updateProduct(Product product, long actorUserId, Instant now) {
        ProductEntity entity = productRepo.findById(product.id())
                .orElseThrow(() -> new ProductNotFoundException(product.id()));
        entity.update(
                product.categoryId(),
                product.code(),
                product.barcode(),
                product.name(),
                product.minStock(),
                product.currentCostPrice(),
                product.currentSellingPrice(),
                product.active(),
                actorUserId,
                now);
        ProductEntity saved = productRepo.saveAndFlush(entity);
        List<ProductUnitDefinition> units = unitRepo.findAllByProductIdOrderByUnitNameAsc(saved.getId()).stream()
                .map(u -> new ProductUnitDefinition(u.getUnitName(), u.getFactorToBase()))
                .toList();
        return toDomain(saved, units);
    }

    @Override
    @Transactional
    public List<ProductUnitDefinition> replaceUnits(long productId, List<ProductUnitDefinition> units, Instant now) {
        unitRepo.deleteAllByProductId(productId);
        unitRepo.flush();
        return saveUnits(productId, units, now);
    }

    @Override
    @Transactional
    public void appendPriceHistory(PriceHistoryEntry entry) {
        ProductPriceHistoryEntity entity = new ProductPriceHistoryEntity(
                entry.productId(),
                entry.oldCostPrice(),
                entry.newCostPrice(),
                entry.oldSellingPrice(),
                entry.newSellingPrice(),
                entry.changedBy(),
                entry.changedAt());
        priceHistoryRepo.saveAndFlush(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<PriceHistoryEntry> findPriceHistory(long productId, int page, int perPage) {
        Page<ProductPriceHistoryEntity> result = priceHistoryRepo
                .findAllByProductIdOrderByChangedAtDescIdDesc(productId, PageRequest.of(page - 1, perPage));
        List<PriceHistoryEntry> items = result.getContent().stream()
                .map(e -> new PriceHistoryEntry(
                        e.getId(),
                        e.getProductId(),
                        e.getOldCostPrice(),
                        e.getNewCostPrice(),
                        e.getOldSellingPrice(),
                        e.getNewSellingPrice(),
                        e.getChangedBy(),
                        e.getChangedAt()))
                .toList();
        return new PageResult<>(items, page, perPage, result.getTotalElements());
    }

    private List<ProductUnitDefinition> saveUnits(long productId, List<ProductUnitDefinition> units, Instant now) {
        if (units == null || units.isEmpty()) {
            return List.of();
        }
        List<ProductUnitEntity> entities = units.stream()
                .map(u -> new ProductUnitEntity(productId, u.unitName(), u.factorToBase(), now))
                .toList();
        return unitRepo.saveAllAndFlush(entities).stream()
                .map(u -> new ProductUnitDefinition(u.getUnitName(), u.getFactorToBase()))
                .toList();
    }

    private static Product toDomain(ProductEntity entity, List<ProductUnitDefinition> units) {
        return new Product(
                entity.getId(),
                entity.getBusinessUnitId(),
                entity.getCategoryId(),
                entity.getCode(),
                entity.getBarcode(),
                entity.getName(),
                entity.getBaseUnit(),
                entity.getMinStock(),
                entity.getCurrentCostPrice(),
                entity.getCurrentSellingPrice(),
                entity.isActive(),
                units);
    }
}
