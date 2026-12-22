package com.tokorumahan.api.inventory.infrastructure;

import com.tokorumahan.api.inventory.domain.InventoryBatch;
import com.tokorumahan.api.inventory.domain.InventoryPage;
import com.tokorumahan.api.inventory.domain.InventoryRepository;
import com.tokorumahan.api.inventory.domain.ShoppingListItem;
import com.tokorumahan.api.inventory.domain.StockAdjustment;
import com.tokorumahan.api.inventory.domain.StockMovement;
import com.tokorumahan.api.inventory.domain.StockReviewFlag;
import com.tokorumahan.api.products.ProductApi;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class JpaInventoryRepositoryAdapter implements InventoryRepository {

    private final SpringDataInventoryBatchJpaRepository batchRepo;
    private final SpringDataStockMovementJpaRepository movementRepo;
    private final SpringDataStockAdjustmentJpaRepository adjustmentRepo;
    private final SpringDataShoppingListItemJpaRepository shoppingRepo;
    private final SpringDataStockReviewFlagJpaRepository flagRepo;
    private final ProductApi productApi;

    public JpaInventoryRepositoryAdapter(
            SpringDataInventoryBatchJpaRepository batchRepo,
            SpringDataStockMovementJpaRepository movementRepo,
            SpringDataStockAdjustmentJpaRepository adjustmentRepo,
            SpringDataShoppingListItemJpaRepository shoppingRepo,
            SpringDataStockReviewFlagJpaRepository flagRepo,
            ProductApi productApi) {
        this.batchRepo = batchRepo;
        this.movementRepo = movementRepo;
        this.adjustmentRepo = adjustmentRepo;
        this.shoppingRepo = shoppingRepo;
        this.flagRepo = flagRepo;
        this.productApi = productApi;
    }

    @Override
    public InventoryBatch saveBatch(InventoryBatch batch, Instant now) {
        InventoryBatchEntity entity;
        if (batch.id() == null) {
            entity = new InventoryBatchEntity(
                    null,
                    batch.businessUnitId(),
                    batch.productId(),
                    batch.receivedAt(),
                    batch.initialQty(),
                    batch.remainingQty(),
                    batch.unitCost(),
                    batch.sellingPrice(),
                    batch.sourceType(),
                    batch.sourceId(),
                    batch.deficit(),
                    batch.createdBy(),
                    now,
                    now);
        } else {
            entity = batchRepo.findById(batch.id())
                    .orElseThrow(() -> new IllegalStateException("Batch tidak ditemukan: " + batch.id()));
            entity.setRemainingQty(batch.remainingQty());
            entity.setUpdatedAt(now);
        }
        return toBatch(batchRepo.saveAndFlush(entity));
    }

    @Override
    public Optional<InventoryBatch> findBatchById(long batchId) {
        return batchRepo.findById(batchId).map(JpaInventoryRepositoryAdapter::toBatch);
    }

    @Override
    public List<InventoryBatch> findBatchesByProduct(long productId, boolean onlyRemaining) {
        List<InventoryBatchEntity> list = onlyRemaining
                ? batchRepo.findRemainingByProductId(productId)
                : batchRepo.findByProductIdOrderByReceivedAtAscIdAsc(productId);
        return list.stream().map(JpaInventoryRepositoryAdapter::toBatch).toList();
    }

    @Override
    public List<InventoryBatch> findAvailableBatches(UUID businessUnitId, long productId) {
        return batchRepo.findAvailableNormalBatches(businessUnitId, productId).stream()
                .map(JpaInventoryRepositoryAdapter::toBatch)
                .toList();
    }

    @Override
    public Map<Long, BigDecimal> sumRemainingQtyByProductIds(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Object[] row : batchRepo.sumRemainingByProductIds(productIds)) {
            result.put(((Number) row[0]).longValue(), (BigDecimal) row[1]);
        }
        return result;
    }

    @Override
    public BigDecimal sumRemainingQtyForProduct(UUID businessUnitId, long productId) {
        BigDecimal sum = batchRepo.sumRemainingForProduct(businessUnitId, productId);
        return sum == null ? BigDecimal.ZERO : sum;
    }

    @Override
    public StockMovement appendMovement(StockMovement movement, Instant now) {
        StockMovementEntity saved = movementRepo.saveAndFlush(new StockMovementEntity(
                movement.businessUnitId(),
                movement.productId(),
                movement.batchId(),
                movement.movementType(),
                movement.quantityChange(),
                movement.sourceType(),
                movement.sourceId(),
                movement.occurredAt(),
                movement.createdBy(),
                movement.note(),
                now));
        return toMovement(saved);
    }

    @Override
    public InventoryPage<StockMovement> findMovements(
            UUID businessUnitId,
            Long productId,
            String movementType,
            Instant fromInclusive,
            Instant toExclusive,
            int page,
            int perPage) {
        Specification<StockMovementEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (productId != null) {
                predicates.add(cb.equal(root.get("productId"), productId));
            }
            if (movementType != null) {
                predicates.add(cb.equal(root.get("movementType"), movementType));
            }
            if (fromInclusive != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), fromInclusive));
            }
            if (toExclusive != null) {
                predicates.add(cb.lessThan(root.get("occurredAt"), toExclusive));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
        Page<StockMovementEntity> result = movementRepo.findAll(spec, pageable);
        return new InventoryPage<>(
                result.getContent().stream().map(JpaInventoryRepositoryAdapter::toMovement).toList(),
                page,
                perPage,
                result.getTotalElements());
    }

    @Override
    public StockAdjustment saveAdjustment(StockAdjustment adjustment, Instant now) {
        StockAdjustmentEntity saved = adjustmentRepo.saveAndFlush(new StockAdjustmentEntity(
                adjustment.businessUnitId(),
                adjustment.productId(),
                adjustment.batchId(),
                adjustment.adjustmentType(),
                adjustment.quantityChange(),
                adjustment.unitCost(),
                adjustment.reason(),
                adjustment.adjustedBy(),
                adjustment.adjustedAt(),
                now));
        return toAdjustment(saved);
    }

    @Override
    public InventoryPage<StockAdjustment> findAdjustments(
            UUID businessUnitId,
            Long productId,
            Instant fromInclusive,
            Instant toExclusive,
            int page,
            int perPage) {
        Specification<StockAdjustmentEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (productId != null) {
                predicates.add(cb.equal(root.get("productId"), productId));
            }
            if (fromInclusive != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("adjustedAt"), fromInclusive));
            }
            if (toExclusive != null) {
                predicates.add(cb.lessThan(root.get("adjustedAt"), toExclusive));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("adjustedAt"), Sort.Order.desc("id")));
        Page<StockAdjustmentEntity> result = adjustmentRepo.findAll(spec, pageable);
        return new InventoryPage<>(
                result.getContent().stream().map(JpaInventoryRepositoryAdapter::toAdjustment).toList(),
                page,
                perPage,
                result.getTotalElements());
    }

    @Override
    public ShoppingListItem createShoppingItem(
            UUID businessUnitId,
            long productId,
            BigDecimal plannedQty,
            String unitLabel,
            String note,
            long actorUserId,
            Instant now) {
        ShoppingListItemEntity saved = shoppingRepo.saveAndFlush(new ShoppingListItemEntity(
                businessUnitId, productId, plannedQty, unitLabel, note, "pending",
                actorUserId, now, actorUserId, now));
        return toShoppingItem(saved);
    }

    @Override
    public Optional<ShoppingListItem> findShoppingItemById(long id) {
        return shoppingRepo.findById(id).map(this::toShoppingItem);
    }

    @Override
    public ShoppingListItem updateShoppingItem(
            long id,
            BigDecimal plannedQty,
            String unitLabel,
            String note,
            String status,
            long actorUserId,
            Instant now) {
        ShoppingListItemEntity entity = shoppingRepo.findById(id)
                .orElseThrow(() -> new IllegalStateException("Item daftar belanja tidak ditemukan: " + id));
        entity.setPlannedQty(plannedQty);
        entity.setUnitLabel(unitLabel);
        entity.setNote(note);
        entity.setStatus(status);
        entity.setUpdatedBy(actorUserId);
        entity.setUpdatedAt(now);
        return toShoppingItem(shoppingRepo.saveAndFlush(entity));
    }

    @Override
    public List<ShoppingListItem> findShoppingItems(UUID businessUnitId, String status) {
        Specification<ShoppingListItemEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return shoppingRepo.findAll(spec, Sort.by(Sort.Order.desc("id"))).stream()
                .map(this::toShoppingItem)
                .toList();
    }

    @Override
    public StockReviewFlag saveReviewFlag(StockReviewFlag flag, Instant now) {
        StockReviewFlagEntity entity;
        if (flag.id() == null) {
            entity = new StockReviewFlagEntity(
                    null,
                    flag.businessUnitId(),
                    flag.productId(),
                    flag.saleId(),
                    flag.stockAfter(),
                    flag.status(),
                    flag.detectedAt(),
                    flag.resolutionNote(),
                    flag.resolvedBy(),
                    flag.resolvedAt(),
                    now);
        } else {
            entity = flagRepo.findById(flag.id())
                    .orElseThrow(() -> new IllegalStateException("Review flag tidak ditemukan: " + flag.id()));
            entity.setStatus(flag.status());
            entity.setResolutionNote(flag.resolutionNote());
            entity.setResolvedBy(flag.resolvedBy());
            entity.setResolvedAt(flag.resolvedAt());
        }
        return toReviewFlag(flagRepo.saveAndFlush(entity));
    }

    @Override
    public Optional<StockReviewFlag> findReviewFlagById(long id) {
        return flagRepo.findById(id).map(JpaInventoryRepositoryAdapter::toReviewFlag);
    }

    @Override
    public List<StockReviewFlag> findReviewFlags(UUID businessUnitId, String status) {
        Specification<StockReviewFlagEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return flagRepo.findAll(spec, Sort.by(Sort.Order.desc("detectedAt"), Sort.Order.desc("id"))).stream()
                .map(JpaInventoryRepositoryAdapter::toReviewFlag)
                .toList();
    }

    private ShoppingListItem toShoppingItem(ShoppingListItemEntity e) {
        String productName = productApi.requireProduct(e.getProductId()).name();
        return new ShoppingListItem(
                e.getId(),
                e.getBusinessUnitId(),
                e.getProductId(),
                productName,
                e.getPlannedQty(),
                e.getUnitLabel(),
                e.getNote(),
                e.getStatus());
    }

    private static InventoryBatch toBatch(InventoryBatchEntity e) {
        return new InventoryBatch(
                e.getId(),
                e.getBusinessUnitId(),
                e.getProductId(),
                e.getReceivedAt(),
                e.getInitialQty(),
                e.getRemainingQty(),
                e.getUnitCost(),
                e.getSellingPrice(),
                e.getSourceType(),
                e.getSourceId(),
                e.isDeficit(),
                e.getCreatedBy());
    }

    private static StockMovement toMovement(StockMovementEntity e) {
        return new StockMovement(
                e.getId(),
                e.getBusinessUnitId(),
                e.getProductId(),
                e.getBatchId(),
                e.getMovementType(),
                e.getQuantityChange(),
                e.getSourceType(),
                e.getSourceId(),
                e.getOccurredAt(),
                e.getCreatedBy(),
                e.getNote());
    }

    private static StockAdjustment toAdjustment(StockAdjustmentEntity e) {
        return new StockAdjustment(
                e.getId(),
                e.getBusinessUnitId(),
                e.getProductId(),
                e.getBatchId(),
                e.getAdjustmentType(),
                e.getQuantityChange(),
                e.getUnitCost(),
                e.getReason(),
                e.getAdjustedBy(),
                e.getAdjustedAt());
    }

    private static StockReviewFlag toReviewFlag(StockReviewFlagEntity e) {
        return new StockReviewFlag(
                e.getId(),
                e.getBusinessUnitId(),
                e.getProductId(),
                e.getSaleId(),
                e.getStockAfter(),
                e.getStatus(),
                e.getDetectedAt(),
                e.getResolutionNote(),
                e.getResolvedBy(),
                e.getResolvedAt());
    }
}
