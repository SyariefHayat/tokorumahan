package com.tokorumahan.api.inventory.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.inventory.AllocateStockCommand;
import com.tokorumahan.api.inventory.BatchAllocation;
import com.tokorumahan.api.inventory.InventoryApi;
import com.tokorumahan.api.inventory.InventoryBatchSummary;
import com.tokorumahan.api.inventory.ReceiveStockCommand;
import com.tokorumahan.api.inventory.ReverseSaleAllocationCommand;
import com.tokorumahan.api.inventory.StockDepletedEvent;
import com.tokorumahan.api.inventory.domain.InsufficientStockException;
import com.tokorumahan.api.inventory.domain.InvalidInventoryInputException;
import com.tokorumahan.api.inventory.domain.InventoryBatch;
import com.tokorumahan.api.inventory.domain.InventoryForbiddenException;
import com.tokorumahan.api.inventory.domain.InventoryNotFoundException;
import com.tokorumahan.api.inventory.domain.InventoryPage;
import com.tokorumahan.api.inventory.domain.InventoryRepository;
import com.tokorumahan.api.inventory.domain.ShoppingListItem;
import com.tokorumahan.api.inventory.domain.StockAdjustment;
import com.tokorumahan.api.inventory.domain.StockLevelView;
import com.tokorumahan.api.inventory.domain.StockMovement;
import com.tokorumahan.api.inventory.domain.StockReviewFlag;
import com.tokorumahan.api.inventory.domain.StockStatus;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.ProductApi;
import com.tokorumahan.api.products.ProductSummary;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi persediaan per unit usaha: batch penerimaan, pengeluaran fisik/FIFO dengan HPP aktual,
 * ledger stock_movements append-only, penyesuaian beralasan, daftar kulakan manual, dan review flag
 * (CON-01..05, CON-10, CON-12, CON-13).
 */
@Service
public class InventoryService implements InventoryApi {

    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
    private static final Set<String> VALID_MOVEMENT_TYPES = Set.of(
            "opening", "purchase", "sale", "sale_cancel", "adjustment", "damaged", "lost");
    private static final Set<String> VALID_ADJUSTMENT_TYPES = Set.of("correction", "damaged", "lost");
    private static final Set<String> VALID_SHOPPING_STATUSES = Set.of("pending", "purchased", "cancelled");
    private static final Set<String> VALID_REVIEW_STATUSES = Set.of("open", "resolved");

    private final InventoryRepository repository;
    private final MasterApi masterApi;
    private final ProductApi productApi;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public InventoryService(
            InventoryRepository repository,
            MasterApi masterApi,
            ProductApi productApi,
            AuditApi auditApi,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.repository = repository;
        this.masterApi = masterApi;
        this.productApi = productApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    @Transactional
    public InventoryBatchSummary receiveStock(ReceiveStockCommand command) {
        if (command == null || command.businessUnitId() == null) {
            throw new InvalidInventoryInputException(
                    "Data penerimaan stok tidak valid.", Map.of("business_unit_id", "Unit usaha wajib diisi."));
        }
        productApi.requireProductInBusinessUnit(command.businessUnitId(), command.productId());

        Map<String, String> errors = new LinkedHashMap<>();
        if (command.quantityBase() == null || command.quantityBase().compareTo(BigDecimal.ZERO) <= 0) {
            errors.put("quantity_base", "Kuantitas penerimaan harus lebih besar dari 0.");
        }
        if (command.unitCost() == null || command.unitCost().compareTo(BigDecimal.ZERO) < 0) {
            errors.put("unit_cost", "Harga modal per satuan tidak boleh negatif.");
        }
        if (command.sellingPrice() < 0L) {
            errors.put("selling_price", "Harga jual batch tidak boleh negatif.");
        }
        String sourceType = command.sourceType() == null || command.sourceType().isBlank()
                ? "purchase"
                : command.sourceType().trim();
        if (!"opening".equals(sourceType) && !"purchase".equals(sourceType) && !"adjustment".equals(sourceType)) {
            errors.put("source_type", "Sumber penerimaan tidak valid.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidInventoryInputException("Data penerimaan stok tidak valid.", errors);
        }

        Instant now = clock.instant();
        Instant receivedAt = command.receivedAt() != null ? command.receivedAt() : now;
        BigDecimal qty = scaleQty(command.quantityBase());
        BigDecimal unitCost = scaleCost(command.unitCost());

        InventoryBatch savedBatch = repository.saveBatch(
                new InventoryBatch(
                        null,
                        command.businessUnitId(),
                        command.productId(),
                        receivedAt,
                        qty,
                        qty,
                        unitCost,
                        command.sellingPrice(),
                        sourceType,
                        command.sourceId(),
                        false,
                        command.actorUserId()),
                now);

        String movementType = "opening".equals(sourceType)
                ? "opening"
                : "adjustment".equals(sourceType) ? "adjustment" : "purchase";

        repository.appendMovement(
                new StockMovement(
                        null,
                        command.businessUnitId(),
                        command.productId(),
                        savedBatch.id(),
                        movementType,
                        qty,
                        sourceType,
                        command.sourceId(),
                        receivedAt,
                        command.actorUserId(),
                        normalizeOptional(command.note())),
                now);

        return toBatchSummary(savedBatch);
    }

    @Override
    @Transactional
    public List<BatchAllocation> allocateStock(AllocateStockCommand command) {
        if (command == null || command.businessUnitId() == null) {
            throw new InvalidInventoryInputException(
                    "Data alokasi stok tidak valid.", Map.of("business_unit_id", "Unit usaha wajib diisi."));
        }
        ProductSummary product = productApi.requireProductInBusinessUnit(command.businessUnitId(), command.productId());
        if (command.quantityBase() == null || command.quantityBase().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidInventoryInputException(
                    "Kuantitas pengeluaran stok harus lebih besar dari 0.",
                    Map.of("quantity_base", "Kuantitas harus lebih besar dari 0."));
        }
        String movementType = command.movementType() == null ? "sale" : command.movementType().trim();
        if (!VALID_MOVEMENT_TYPES.contains(movementType)) {
            throw new InvalidInventoryInputException(
                    "Jenis pergerakan stok tidak valid.", Map.of("movement_type", "Jenis pergerakan tidak dikenal."));
        }

        Instant now = clock.instant();
        Instant occurredAt = command.occurredAt() != null ? command.occurredAt() : now;
        BigDecimal requested = scaleQty(command.quantityBase());
        BigDecimal stockBefore = repository.sumRemainingQtyForProduct(command.businessUnitId(), command.productId());

        List<InventoryBatch> candidates = resolveAllocationCandidates(
                command.businessUnitId(), command.productId(), command.preferredBatchId(), command.allowDeficit(), requested);

        if (!command.allowDeficit()) {
            BigDecimal totalAvailable = candidates.stream()
                    .map(InventoryBatch::remainingQty)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (totalAvailable.compareTo(requested) < 0) {
                throw new InsufficientStockException(
                        "Stok produk \"" + product.name() + "\" tidak mencukupi. Tersedia: "
                                + totalAvailable.stripTrailingZeros().toPlainString() + " " + product.baseUnit() + ".");
            }
        }

        List<BatchAllocation> allocations = new ArrayList<>();
        BigDecimal remainingToAllocate = requested;

        for (InventoryBatch batch : candidates) {
            if (remainingToAllocate.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            if (batch.remainingQty().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal take = remainingToAllocate.min(batch.remainingQty());
            BigDecimal updatedRemaining = scaleQty(batch.remainingQty().subtract(take));

            InventoryBatch updatedBatch = new InventoryBatch(
                    batch.id(),
                    batch.businessUnitId(),
                    batch.productId(),
                    batch.receivedAt(),
                    batch.initialQty(),
                    updatedRemaining,
                    batch.unitCost(),
                    batch.sellingPrice(),
                    batch.sourceType(),
                    batch.sourceId(),
                    batch.deficit(),
                    batch.createdBy());
            repository.saveBatch(updatedBatch, now);

            repository.appendMovement(
                    new StockMovement(
                            null,
                            command.businessUnitId(),
                            command.productId(),
                            batch.id(),
                            movementType,
                            take.negate(),
                            command.sourceType() != null ? command.sourceType() : movementType,
                            command.sourceId(),
                            occurredAt,
                            command.actorUserId(),
                            normalizeOptional(command.note())),
                    now);

            allocations.add(new BatchAllocation(
                    batch.id(), take, batch.unitCost(), batch.sellingPrice(), false));
            remainingToAllocate = scaleQty(remainingToAllocate.subtract(take));
        }

        if (remainingToAllocate.compareTo(BigDecimal.ZERO) > 0) {
            if (!command.allowDeficit()) {
                throw new InsufficientStockException(
                        "Stok produk \"" + product.name() + "\" tidak mencukupi. Tersedia: "
                                + stockBefore.stripTrailingZeros().toPlainString() + " " + product.baseUnit() + ".");
            }
            // Konflik sinkronisasi offline (AC-INV-016 / OFF-008): catat batch defisit + penanda review
            BigDecimal deficitQty = remainingToAllocate;
            InventoryBatch deficitBatch = repository.saveBatch(
                    new InventoryBatch(
                            null,
                            command.businessUnitId(),
                            command.productId(),
                            occurredAt,
                            BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP),
                            deficitQty.negate(),
                            BigDecimal.valueOf(product.currentCostPrice()).setScale(2, RoundingMode.HALF_UP),
                            product.currentSellingPrice(),
                            "deficit",
                            command.sourceId(),
                            true,
                            command.actorUserId()),
                    now);

            repository.appendMovement(
                    new StockMovement(
                            null,
                            command.businessUnitId(),
                            command.productId(),
                            deficitBatch.id(),
                            movementType,
                            deficitQty.negate(),
                            command.sourceType() != null ? command.sourceType() : movementType,
                            command.sourceId(),
                            occurredAt,
                            command.actorUserId(),
                            normalizeOptional(command.note())),
                    now);

            allocations.add(new BatchAllocation(
                    deficitBatch.id(), deficitQty, deficitBatch.unitCost(), deficitBatch.sellingPrice(), true));

            BigDecimal stockAfterDeficit = repository.sumRemainingQtyForProduct(
                    command.businessUnitId(), command.productId());

            repository.saveReviewFlag(
                    new StockReviewFlag(
                            null,
                            command.businessUnitId(),
                            command.productId(),
                            command.sourceId(),
                            stockAfterDeficit,
                            "open",
                            occurredAt,
                            null,
                            null,
                            null),
                    now);
        }

        BigDecimal stockAfter = repository.sumRemainingQtyForProduct(command.businessUnitId(), command.productId());
        if (stockBefore.compareTo(BigDecimal.ZERO) > 0 && stockAfter.compareTo(BigDecimal.ZERO) <= 0) {
            eventPublisher.publishEvent(new StockDepletedEvent(
                    command.businessUnitId(), command.productId(), product.name(), occurredAt));
        }

        return List.copyOf(allocations);
    }

    @Override
    @Transactional
    public void reverseSaleAllocation(ReverseSaleAllocationCommand command) {
        if (command == null || command.businessUnitId() == null || command.allocations() == null
                || command.allocations().isEmpty()) {
            throw new InvalidInventoryInputException(
                    "Data pembalikan stok penjualan tidak valid.",
                    Map.of("allocations", "Minimal satu alokasi batch harus disertakan."));
        }
        productApi.requireProductInBusinessUnit(command.businessUnitId(), command.productId());
        Instant now = clock.instant();
        Instant occurredAt = command.occurredAt() != null ? command.occurredAt() : now;

        for (ReverseSaleAllocationCommand.BatchQuantity item : command.allocations()) {
            if (item.quantity() == null || item.quantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidInventoryInputException(
                        "Kuantitas pembalikan harus lebih besar dari 0.",
                        Map.of("quantity", "Kuantitas pembalikan harus positif."));
            }
            InventoryBatch batch = repository.findBatchById(item.batchId())
                    .orElseThrow(() -> new InventoryNotFoundException("Batch tidak ditemukan: " + item.batchId()));
            if (!batch.businessUnitId().equals(command.businessUnitId())
                    || batch.productId() != command.productId()) {
                throw new InvalidInventoryInputException(
                        "Batch tidak sesuai dengan unit usaha atau produk.",
                        Map.of("batch_id", "Batch bukan milik produk dan unit usaha yang diminta."));
            }
            BigDecimal qty = scaleQty(item.quantity());
            InventoryBatch restored = new InventoryBatch(
                    batch.id(),
                    batch.businessUnitId(),
                    batch.productId(),
                    batch.receivedAt(),
                    batch.initialQty(),
                    scaleQty(batch.remainingQty().add(qty)),
                    batch.unitCost(),
                    batch.sellingPrice(),
                    batch.sourceType(),
                    batch.sourceId(),
                    batch.deficit(),
                    batch.createdBy());
            repository.saveBatch(restored, now);

            repository.appendMovement(
                    new StockMovement(
                            null,
                            command.businessUnitId(),
                            command.productId(),
                            batch.id(),
                            "sale_cancel",
                            qty,
                            "sale_cancel",
                            command.saleId(),
                            occurredAt,
                            command.actorUserId(),
                            normalizeOptional(command.note())),
                    now);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryBatchSummary> listProductBatches(long productId, boolean onlyRemaining) {
        productApi.requireProduct(productId);
        return repository.findBatchesByProduct(productId, onlyRemaining).stream()
                .map(InventoryService::toBatchSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InventoryBatchSummary> listProductBatchesForOwner(
            AuthenticatedSession actor,
            long productId,
            boolean onlyRemaining) {
        requireOwner(actor);
        return listProductBatches(productId, onlyRemaining);
    }

    @Transactional(readOnly = true)
    public InventoryPage<StockLevelView> listStockLevels(
            UUID businessUnitId,
            String stockStatusFilter,
            int page,
            int perPage) {
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        StockStatus requestedStatus = parseOptionalStockStatus(stockStatusFilter);
        List<StockLevelView> all = buildStockLevels(businessUnitId);
        List<StockLevelView> filtered = requestedStatus == null
                ? all
                : all.stream().filter(s -> s.stockStatus() == requestedStatus).toList();

        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        int from = Math.min((safePage - 1) * safePerPage, filtered.size());
        int to = Math.min(from + safePerPage, filtered.size());
        return new InventoryPage<>(filtered.subList(from, to), safePage, safePerPage, filtered.size());
    }

    @Transactional(readOnly = true)
    public List<StockLevelView> listLowStock(AuthenticatedSession actor, UUID businessUnitId) {
        requireOwner(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        return buildStockLevels(businessUnitId).stream()
                .filter(s -> s.stockStatus() == StockStatus.RENDAH || s.stockStatus() == StockStatus.HABIS)
                .toList();
    }

    @Transactional(readOnly = true)
    public InventoryPage<StockMovement> listMovements(
            AuthenticatedSession actor,
            UUID businessUnitId,
            Long productId,
            String movementType,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage) {
        requireOwner(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        String normalizedType = normalizeOptional(movementType);
        if (normalizedType != null && !VALID_MOVEMENT_TYPES.contains(normalizedType)) {
            throw new InvalidInventoryInputException(
                    "Filter jenis pergerakan tidak valid.",
                    Map.of("movement_type", "Jenis pergerakan stok tidak dikenal."));
        }
        Instant fromInstant = from != null ? from.atStartOfDay(WIB).toInstant() : null;
        Instant toInstant = to != null ? to.plusDays(1).atStartOfDay(WIB).toInstant() : null;
        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        return repository.findMovements(
                businessUnitId, productId, normalizedType, fromInstant, toInstant, safePage, safePerPage);
    }

    @Transactional
    public StockAdjustment createStockAdjustment(
            AuthenticatedSession actor,
            UUID businessUnitId,
            long productId,
            Long batchId,
            String adjustmentType,
            BigDecimal quantityChange,
            BigDecimal unitCost,
            Long sellingPrice,
            String rawReason) {
        requireOwner(actor);
        ProductSummary product = productApi.requireProductInBusinessUnit(businessUnitId, productId);

        Map<String, String> errors = new LinkedHashMap<>();
        String type = adjustmentType == null ? "" : adjustmentType.trim();
        if (!VALID_ADJUSTMENT_TYPES.contains(type)) {
            errors.put("adjustment_type", "Jenis penyesuaian harus salah satu dari: correction, damaged, lost.");
        }
        String reason = rawReason == null ? "" : rawReason.trim();
        if (reason.isEmpty() || reason.length() > 500) {
            errors.put("reason", "Alasan penyesuaian wajib diisi (1-500 karakter).");
        }
        if (quantityChange == null || quantityChange.compareTo(BigDecimal.ZERO) == 0) {
            errors.put("quantity_change", "Perubahan kuantitas tidak boleh nol.");
        } else {
            if (("damaged".equals(type) || "lost".equals(type)) && quantityChange.compareTo(BigDecimal.ZERO) > 0) {
                errors.put("quantity_change", "Pencatatan barang rusak atau hilang harus bernilai negatif.");
            }
            if ("correction".equals(type) && quantityChange.compareTo(BigDecimal.ZERO) > 0) {
                if (unitCost == null || unitCost.compareTo(BigDecimal.ZERO) < 0) {
                    errors.put("unit_cost", "Harga modal per satuan wajib diisi (>= 0) saat menambah stok.");
                }
                if (sellingPrice != null && sellingPrice < 0L) {
                    errors.put("selling_price", "Harga jual batch tidak boleh negatif.");
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidInventoryInputException("Data penyesuaian stok tidak valid.", errors);
        }

        Instant now = clock.instant();
        BigDecimal scaledDelta = scaleQty(quantityChange);
        BigDecimal scaledUnitCost = unitCost != null ? scaleCost(unitCost) : null;
        Long effectiveBatchId = batchId;

        StockAdjustment savedAdjustment = repository.saveAdjustment(
                new StockAdjustment(
                        null,
                        businessUnitId,
                        productId,
                        batchId,
                        type,
                        scaledDelta,
                        scaledUnitCost,
                        reason,
                        actor.userId(),
                        now),
                now);

        if (scaledDelta.compareTo(BigDecimal.ZERO) > 0) {
            long targetSellingPrice = sellingPrice != null ? sellingPrice : product.currentSellingPrice();
            InventoryBatchSummary createdBatch = receiveStock(new ReceiveStockCommand(
                    businessUnitId,
                    productId,
                    scaledDelta,
                    scaledUnitCost,
                    targetSellingPrice,
                    "adjustment",
                    savedAdjustment.id(),
                    now,
                    actor.userId(),
                    reason));
            effectiveBatchId = createdBatch.id();
        } else {
            String movementType = "correction".equals(type) ? "adjustment" : type;
            List<BatchAllocation> allocations = allocateStock(new AllocateStockCommand(
                    businessUnitId,
                    productId,
                    batchId,
                    scaledDelta.abs(),
                    movementType,
                    type,
                    savedAdjustment.id(),
                    false,
                    now,
                    actor.userId(),
                    reason));
            if (effectiveBatchId == null && allocations.size() == 1) {
                effectiveBatchId = allocations.getFirst().batchId();
            }
        }

        StockAdjustment result = new StockAdjustment(
                savedAdjustment.id(),
                savedAdjustment.businessUnitId(),
                savedAdjustment.productId(),
                effectiveBatchId,
                savedAdjustment.adjustmentType(),
                savedAdjustment.quantityChange(),
                savedAdjustment.unitCost(),
                savedAdjustment.reason(),
                savedAdjustment.adjustedBy(),
                savedAdjustment.adjustedAt());

        String auditAction = switch (type) {
            case "damaged" -> "STOCK_DAMAGED_RECORDED";
            case "lost" -> "STOCK_LOST_RECORDED";
            default -> "STOCK_ADJUSTED";
        };
        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                auditAction,
                "stock_adjustment",
                String.valueOf(savedAdjustment.id()),
                null,
                "{\"product_id\":" + productId
                        + ",\"adjustment_type\":\"" + type
                        + "\",\"quantity_change\":" + scaledDelta.toPlainString()
                        + ",\"batch_id\":" + effectiveBatchId + "}",
                reason));

        return result;
    }

    @Transactional(readOnly = true)
    public InventoryPage<StockAdjustment> listStockAdjustments(
            AuthenticatedSession actor,
            UUID businessUnitId,
            Long productId,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage) {
        requireOwner(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        Instant fromInstant = from != null ? from.atStartOfDay(WIB).toInstant() : null;
        Instant toInstant = to != null ? to.plusDays(1).atStartOfDay(WIB).toInstant() : null;
        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        return repository.findAdjustments(businessUnitId, productId, fromInstant, toInstant, safePage, safePerPage);
    }

    @Transactional(readOnly = true)
    public List<ShoppingListItem> listShoppingList(
            AuthenticatedSession actor,
            UUID businessUnitId,
            String status) {
        requireOwner(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        String normalizedStatus = normalizeOptional(status);
        if (normalizedStatus != null && !VALID_SHOPPING_STATUSES.contains(normalizedStatus)) {
            throw new InvalidInventoryInputException(
                    "Filter status daftar belanja tidak valid.",
                    Map.of("status", "Status harus salah satu dari: pending, purchased, cancelled."));
        }
        return repository.findShoppingItems(businessUnitId, normalizedStatus);
    }

    @Transactional
    public ShoppingListItem createShoppingListItem(
            AuthenticatedSession actor,
            UUID businessUnitId,
            long productId,
            BigDecimal plannedQty,
            String unitLabel,
            String note) {
        requireOwner(actor);
        productApi.requireProductInBusinessUnit(businessUnitId, productId);

        Map<String, String> errors = new LinkedHashMap<>();
        if (plannedQty == null || plannedQty.compareTo(BigDecimal.ZERO) <= 0) {
            errors.put("planned_qty", "Jumlah rencana kulakan harus lebih besar dari 0.");
        }
        String normalizedUnit = normalizeOptional(unitLabel);
        if (normalizedUnit != null && normalizedUnit.length() > 50) {
            errors.put("unit_label", "Label satuan maksimal 50 karakter.");
        }
        String normalizedNote = normalizeOptional(note);
        if (normalizedNote != null && normalizedNote.length() > 500) {
            errors.put("note", "Catatan maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidInventoryInputException("Data item daftar belanja tidak valid.", errors);
        }

        Instant now = clock.instant();
        ShoppingListItem created = repository.createShoppingItem(
                businessUnitId, productId, scaleQty(plannedQty), normalizedUnit, normalizedNote, actor.userId(), now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                "SHOPPING_LIST_ITEM_CREATED",
                "shopping_list_item",
                String.valueOf(created.id()),
                null,
                "{\"product_id\":" + productId + ",\"planned_qty\":" + created.plannedQty().toPlainString() + "}",
                null));

        return created;
    }

    @Transactional
    public ShoppingListItem updateShoppingListItem(
            AuthenticatedSession actor,
            long id,
            BigDecimal plannedQty,
            boolean unitLabelProvided,
            String unitLabel,
            boolean noteProvided,
            String note,
            String status) {
        requireOwner(actor);
        ShoppingListItem existing = repository.findShoppingItemById(id)
                .orElseThrow(() -> new InventoryNotFoundException("Item daftar belanja tidak ditemukan: " + id));

        if (plannedQty == null && !unitLabelProvided && !noteProvided && status == null) {
            throw new InvalidInventoryInputException(
                    "Minimal satu perubahan item daftar belanja harus diisi.",
                    Map.of("status", "Isi perubahan yang ingin disimpan."));
        }

        Map<String, String> errors = new LinkedHashMap<>();
        BigDecimal targetQty = existing.plannedQty();
        if (plannedQty != null) {
            if (plannedQty.compareTo(BigDecimal.ZERO) <= 0) {
                errors.put("planned_qty", "Jumlah rencana kulakan harus lebih besar dari 0.");
            } else {
                targetQty = scaleQty(plannedQty);
            }
        }
        String targetUnit = unitLabelProvided ? normalizeOptional(unitLabel) : existing.unitLabel();
        if (targetUnit != null && targetUnit.length() > 50) {
            errors.put("unit_label", "Label satuan maksimal 50 karakter.");
        }
        String targetNote = noteProvided ? normalizeOptional(note) : existing.note();
        if (targetNote != null && targetNote.length() > 500) {
            errors.put("note", "Catatan maksimal 500 karakter.");
        }
        String targetStatus = existing.status();
        if (status != null) {
            String trimmed = status.trim();
            if (!VALID_SHOPPING_STATUSES.contains(trimmed)) {
                errors.put("status", "Status harus salah satu dari: pending, purchased, cancelled.");
            } else {
                targetStatus = trimmed;
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidInventoryInputException("Data pembaruan daftar belanja tidak valid.", errors);
        }

        Instant now = clock.instant();
        ShoppingListItem updated = repository.updateShoppingItem(
                id, targetQty, targetUnit, targetNote, targetStatus, actor.userId(), now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                updated.businessUnitId(),
                "SHOPPING_LIST_ITEM_UPDATED",
                "shopping_list_item",
                String.valueOf(updated.id()),
                "{\"status\":\"" + existing.status() + "\",\"planned_qty\":" + existing.plannedQty().toPlainString() + "}",
                "{\"status\":\"" + updated.status() + "\",\"planned_qty\":" + updated.plannedQty().toPlainString() + "}",
                null));

        return updated;
    }

    @Transactional(readOnly = true)
    public List<StockReviewFlag> listReviewFlags(
            AuthenticatedSession actor,
            UUID businessUnitId,
            String status) {
        requireOwner(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        String normalizedStatus = normalizeOptional(status);
        if (normalizedStatus != null && !VALID_REVIEW_STATUSES.contains(normalizedStatus)) {
            throw new InvalidInventoryInputException(
                    "Filter status penanda konflik tidak valid.",
                    Map.of("status", "Status harus salah satu dari: open, resolved."));
        }
        return repository.findReviewFlags(businessUnitId, normalizedStatus);
    }

    @Transactional
    public StockReviewFlag resolveReviewFlag(
            AuthenticatedSession actor,
            long id,
            String rawResolutionNote) {
        requireOwner(actor);
        StockReviewFlag existing = repository.findReviewFlagById(id)
                .orElseThrow(() -> new InventoryNotFoundException("Penanda konflik stok tidak ditemukan: " + id));

        String note = rawResolutionNote == null ? "" : rawResolutionNote.trim();
        if (note.isEmpty() || note.length() > 500) {
            throw new InvalidInventoryInputException(
                    "Catatan penyelesaian wajib diisi.",
                    Map.of("resolution_note", "Catatan penyelesaian wajib diisi (1-500 karakter)."));
        }
        if ("resolved".equals(existing.status())) {
            throw new InvalidInventoryInputException(
                    "Penanda konflik stok ini sudah ditutup sebelumnya.",
                    Map.of("status", "Penanda konflik sudah berstatus resolved."));
        }

        Instant now = clock.instant();
        StockReviewFlag resolved = repository.saveReviewFlag(
                new StockReviewFlag(
                        existing.id(),
                        existing.businessUnitId(),
                        existing.productId(),
                        existing.saleId(),
                        existing.stockAfter(),
                        "resolved",
                        existing.detectedAt(),
                        note,
                        actor.userId(),
                        now),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                resolved.businessUnitId(),
                "STOCK_REVIEW_FLAG_RESOLVED",
                "stock_review_flag",
                String.valueOf(resolved.id()),
                "{\"status\":\"open\"}",
                "{\"status\":\"resolved\"}",
                note));

        return resolved;
    }

    private List<InventoryBatch> resolveAllocationCandidates(
            UUID businessUnitId,
            long productId,
            Long preferredBatchId,
            boolean allowDeficit,
            BigDecimal requested) {
        if (preferredBatchId == null) {
            return repository.findAvailableBatches(businessUnitId, productId);
        }
        InventoryBatch preferred = repository.findBatchById(preferredBatchId)
                .orElseThrow(() -> new InventoryNotFoundException("Batch tidak ditemukan: " + preferredBatchId));
        if (!preferred.businessUnitId().equals(businessUnitId) || preferred.productId() != productId) {
            throw new InvalidInventoryInputException(
                    "Batch tidak sesuai dengan unit usaha atau produk.",
                    Map.of("batch_id", "Batch bukan milik produk dan unit usaha yang diminta."));
        }
        if (preferred.deficit()) {
            throw new InvalidInventoryInputException(
                    "Batch defisit tidak dapat dipilih secara manual.",
                    Map.of("batch_id", "Pilih batch persediaan normal yang tersedia."));
        }
        if (!allowDeficit && preferred.remainingQty().compareTo(requested) < 0) {
            throw new InsufficientStockException(
                    "Sisa kuantitas pada batch #" + preferredBatchId + " tidak mencukupi. Tersedia: "
                            + preferred.remainingQty().stripTrailingZeros().toPlainString() + ".");
        }
        List<InventoryBatch> ordered = new ArrayList<>();
        ordered.add(preferred);
        for (InventoryBatch other : repository.findAvailableBatches(businessUnitId, productId)) {
            if (!other.id().equals(preferred.id())) {
                ordered.add(other);
            }
        }
        return ordered;
    }

    @Override
    @Transactional(readOnly = true)
    public int countLowOrEmptyStock(UUID businessUnitId) {
        if (businessUnitId == null) {
            return 0;
        }
        masterApi.requireBusinessUnit(businessUnitId);
        return (int) buildStockLevels(businessUnitId).stream()
                .filter(level -> level.stockStatus() == StockStatus.RENDAH || level.stockStatus() == StockStatus.HABIS)
                .count();
    }

    private List<StockLevelView> buildStockLevels(UUID businessUnitId) {
        List<ProductSummary> products = productApi.listProductsByBusinessUnit(businessUnitId);
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> ids = products.stream().map(ProductSummary::id).toList();
        Map<Long, BigDecimal> sums = repository.sumRemainingQtyByProductIds(ids);

        return products.stream()
                .sorted(Comparator.comparing(ProductSummary::name, String.CASE_INSENSITIVE_ORDER))
                .map(p -> {
                    BigDecimal qty = scaleQty(sums.getOrDefault(p.id(), BigDecimal.ZERO));
                    StockStatus status = StockStatus.fromQuantity(qty, p.minStock());
                    return new StockLevelView(
                            p.id(),
                            p.businessUnitId(),
                            p.name(),
                            p.baseUnit(),
                            p.minStock(),
                            qty,
                            status);
                })
                .toList();
    }

    private static StockStatus parseOptionalStockStatus(String raw) {
        String normalized = normalizeOptional(raw);
        if (normalized == null) {
            return null;
        }
        return switch (normalized) {
            case "aman" -> StockStatus.AMAN;
            case "rendah" -> StockStatus.RENDAH;
            case "habis" -> StockStatus.HABIS;
            default -> throw new InvalidInventoryInputException(
                    "Filter status stok tidak valid.",
                    Map.of("stock_status", "Status stok harus salah satu dari: aman, rendah, habis."));
        };
    }

    private static void requireOwner(AuthenticatedSession actor) {
        if (actor == null || !actor.isOwner()) {
            throw new InventoryForbiddenException();
        }
    }

    private static BigDecimal scaleQty(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP);
    }

    private static BigDecimal scaleCost(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static InventoryBatchSummary toBatchSummary(InventoryBatch batch) {
        return new InventoryBatchSummary(
                batch.id(),
                batch.businessUnitId(),
                batch.productId(),
                batch.receivedAt(),
                batch.initialQty(),
                batch.remainingQty(),
                batch.unitCost(),
                batch.sellingPrice(),
                batch.sourceType(),
                batch.deficit());
    }
}
