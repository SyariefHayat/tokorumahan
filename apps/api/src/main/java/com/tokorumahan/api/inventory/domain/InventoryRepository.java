package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi domain Inventory (INV). */
public interface InventoryRepository {

    InventoryBatch saveBatch(InventoryBatch batch, Instant now);

    Optional<InventoryBatch> findBatchById(long batchId);

    List<InventoryBatch> findBatchesByProduct(long productId, boolean onlyRemaining);

    List<InventoryBatch> findAvailableBatches(UUID businessUnitId, long productId);

    Map<Long, BigDecimal> sumRemainingQtyByProductIds(List<Long> productIds);

    BigDecimal sumRemainingQtyForProduct(UUID businessUnitId, long productId);

    StockMovement appendMovement(StockMovement movement, Instant now);

    InventoryPage<StockMovement> findMovements(
            UUID businessUnitId,
            Long productId,
            String movementType,
            Instant fromInclusive,
            Instant toExclusive,
            int page,
            int perPage);

    StockAdjustment saveAdjustment(StockAdjustment adjustment, Instant now);

    InventoryPage<StockAdjustment> findAdjustments(
            UUID businessUnitId,
            Long productId,
            Instant fromInclusive,
            Instant toExclusive,
            int page,
            int perPage);

    ShoppingListItem createShoppingItem(
            UUID businessUnitId,
            long productId,
            BigDecimal plannedQty,
            String unitLabel,
            String note,
            long actorUserId,
            Instant now);

    Optional<ShoppingListItem> findShoppingItemById(long id);

    ShoppingListItem updateShoppingItem(
            long id,
            BigDecimal plannedQty,
            String unitLabel,
            String note,
            String status,
            long actorUserId,
            Instant now);

    List<ShoppingListItem> findShoppingItems(UUID businessUnitId, String status);

    StockReviewFlag saveReviewFlag(StockReviewFlag flag, Instant now);

    Optional<StockReviewFlag> findReviewFlagById(long id);

    List<StockReviewFlag> findReviewFlags(UUID businessUnitId, String status);
}
