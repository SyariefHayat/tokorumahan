package com.tokorumahan.api.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.inventory.application.InventoryService;
import com.tokorumahan.api.inventory.domain.InsufficientStockException;
import com.tokorumahan.api.inventory.domain.InvalidInventoryInputException;
import com.tokorumahan.api.inventory.domain.InventoryBatch;
import com.tokorumahan.api.inventory.domain.InventoryForbiddenException;
import com.tokorumahan.api.inventory.domain.InventoryPage;
import com.tokorumahan.api.inventory.domain.InventoryRepository;
import com.tokorumahan.api.inventory.domain.ShoppingListItem;
import com.tokorumahan.api.inventory.domain.StockAdjustment;
import com.tokorumahan.api.inventory.domain.StockLevelView;
import com.tokorumahan.api.inventory.domain.StockMovement;
import com.tokorumahan.api.inventory.domain.StockReviewFlag;
import com.tokorumahan.api.inventory.domain.StockStatus;
import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.CategorySummary;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.ProductApi;
import com.tokorumahan.api.products.ProductNotFoundException;
import com.tokorumahan.api.products.ProductSummary;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class InventoryServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID LPG_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private static final AuthenticatedSession OWNER =
            new AuthenticatedSession(1L, 10L, "pemilik", "Ibu Sari", "owner", true, false);
    private static final AuthenticatedSession CASHIER =
            new AuthenticatedSession(2L, 20L, "kasir", "Mbak Ani", "cashier", true, false);

    private InMemoryInventoryRepository repository;
    private RecordingAuditApi auditApi;
    private List<Object> publishedEvents;
    private InventoryService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryInventoryRepository();
        auditApi = new RecordingAuditApi();
        publishedEvents = new ArrayList<>();
        ApplicationEventPublisher publisher = publishedEvents::add;
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-23T05:00:00Z"), ZoneOffset.UTC);
        service = new InventoryService(repository, new StubMasterApi(), new StubProductApi(), auditApi, publisher, fixedClock);
    }

    @Test
    @Tag("REQ-F-INV-001")
    @Tag("REQ-F-INV-004")
    @Tag("REQ-F-INV-005")
    @Tag("REQ-F-INV-006")
    @Tag("REQ-F-INV-009")
    void receivesMultipleBatchesAllowsPhysicalBatchSelectionPreservesBatchPricesAndReversesSale() {
        // Batch lama: modal 12.000, jual 14.000
        InventoryBatchSummary batch1 = service.receiveStock(new ReceiveStockCommand(
                SEMBAKO_ID, 1L, new BigDecimal("10"), new BigDecimal("12000"), 14_000L,
                "purchase", 100L, Instant.parse("2026-12-20T01:00:00Z"), 1L, "Kulakan 1"));
        // Batch baru: modal 13.000, jual 15.500 (harga batch lama tidak berubah, AC-INV-006)
        InventoryBatchSummary batch2 = service.receiveStock(new ReceiveStockCommand(
                SEMBAKO_ID, 1L, new BigDecimal("15"), new BigDecimal("13000"), 15_500L,
                "purchase", 101L, Instant.parse("2026-12-22T01:00:00Z"), 1L, "Kulakan 2"));

        // Keluarkan stok dari batch fisik #2 (bukan memaksa urutan tanggal penerimaan, CON-05 / AC-INV-005)
        List<BatchAllocation> allocations = service.allocateStock(new AllocateStockCommand(
                SEMBAKO_ID, 1L, batch2.id(), new BigDecimal("5"),
                "sale", "sale", 500L, false, Instant.parse("2026-12-23T05:00:00Z"), 2L, "Penjualan #500"));

        assertThat(allocations).hasSize(1);
        assertThat(allocations.getFirst().batchId()).isEqualTo(batch2.id());
        assertThat(allocations.getFirst().unitCost()).isEqualByComparingTo("13000.00");
        assertThat(allocations.getFirst().sellingPrice()).isEqualTo(15_500L);

        // Batch 1 tetap utuh 10 kg dengan harga jual lama 14.000; batch 2 sisa 10 kg
        List<InventoryBatchSummary> batches = service.listProductBatches(1L, true);
        assertThat(batches).hasSize(2);
        assertThat(batches.get(0).remainingQty()).isEqualByComparingTo("10.000");
        assertThat(batches.get(0).sellingPrice()).isEqualTo(14_000L);
        assertThat(batches.get(1).remainingQty()).isEqualByComparingTo("10.000");

        // Pembatalan penjualan mengembalikan stok ke batch asal + movement sale_cancel (AC-INV-009)
        service.reverseSaleAllocation(new ReverseSaleAllocationCommand(
                SEMBAKO_ID, 1L, 500L,
                List.of(new ReverseSaleAllocationCommand.BatchQuantity(batch2.id(), new BigDecimal("5"))),
                Instant.parse("2026-12-23T05:10:00Z"), 1L, "Batal jual #500"));

        InventoryBatchSummary restoredBatch2 = service.listProductBatches(1L, true).stream()
                .filter(b -> b.id() == batch2.id()).findFirst().orElseThrow();
        assertThat(restoredBatch2.remainingQty()).isEqualByComparingTo("15.000");

        // Seluruh 4 pergerakan tercatat di stock_movements
        InventoryPage<StockMovement> movements = service.listMovements(OWNER, SEMBAKO_ID, 1L, null, null, null, 1, 25);
        assertThat(movements.total()).isEqualTo(4);
    }

    @Test
    @Tag("REQ-F-INV-007")
    @Tag("REQ-F-INV-008")
    @Tag("REQ-F-INV-010")
    @Tag("REQ-F-INV-011")
    @Tag("REQ-F-INV-016")
    void handlesAdjustmentsDamagedStockLowAndDepletedEventAndRejectsNegativeOrEmptyReason() {
        // Koreksi positif wajib unit_cost & reason (AC-INV-007)
        assertThatThrownBy(() -> service.createStockAdjustment(
                OWNER, SEMBAKO_ID, 1L, null, "correction", new BigDecimal("5"),
                new BigDecimal("12000"), null, "   "))
                .isInstanceOf(InvalidInventoryInputException.class);
        assertThatThrownBy(() -> service.createStockAdjustment(
                OWNER, SEMBAKO_ID, 1L, null, "correction", new BigDecimal("5"),
                null, null, "Stok awal"))
                .isInstanceOf(InvalidInventoryInputException.class);

        // Tambah stok 8 kg (min_stock produk #1 = 10 -> status rendah)
        StockAdjustment added = service.createStockAdjustment(
                OWNER, SEMBAKO_ID, 1L, null, "correction", new BigDecimal("8"),
                new BigDecimal("12000"), 14_500L, "Stok opname awal");
        assertThat(added.id()).isNotNull();
        assertThat(service.listLowStock(OWNER, SEMBAKO_ID))
                .anySatisfy(s -> {
                    assertThat(s.productId()).isEqualTo(1L);
                    assertThat(s.stockStatus()).isEqualTo(StockStatus.RENDAH);
                });

        // Pengurangan melebihi saldo ditolak 409 INSUFFICIENT_STOCK (non-negatif, CON-05)
        assertThatThrownBy(() -> service.createStockAdjustment(
                OWNER, SEMBAKO_ID, 1L, null, "damaged", new BigDecimal("-9"),
                null, null, "Karung robek"))
                .isInstanceOf(InsufficientStockException.class);

        // Catat barang rusak 8 kg -> stok jadi 0 (HABIS) + StockDepletedEvent diterbitkan (AC-INV-016)
        service.createStockAdjustment(
                OWNER, SEMBAKO_ID, 1L, null, "damaged", new BigDecimal("-8"),
                null, null, "Beras basah terkena bocor");

        assertThat(publishedEvents).hasSize(1);
        assertThat(publishedEvents.getFirst()).isInstanceOf(StockDepletedEvent.class);
        assertThat(auditApi.entries).hasSize(2);
    }

    @Test
    @Tag("REQ-F-INV-012")
    @Tag("REQ-F-INV-013")
    @Tag("REQ-F-INV-015")
    @Tag("REQ-F-OFF-008")
    void supportsOfflineDeficitReviewFlagManualShoppingListAndEnforcesOwnerRbac() {
        // Offline sync conflict (allowDeficit = true) -> buat deficit batch + open review flag
        List<BatchAllocation> deficitAlloc = service.allocateStock(new AllocateStockCommand(
                SEMBAKO_ID, 1L, null, new BigDecimal("3"),
                "sale", "sale", 777L, true, Instant.parse("2026-12-23T05:00:00Z"), 2L, "Sync offline #777"));
        assertThat(deficitAlloc).hasSize(1);
        assertThat(deficitAlloc.getFirst().deficit()).isTrue();

        List<StockReviewFlag> openFlags = service.listReviewFlags(OWNER, SEMBAKO_ID, "open");
        assertThat(openFlags).hasSize(1);
        assertThat(openFlags.getFirst().saleId()).isEqualTo(777L);
        assertThat(openFlags.getFirst().stockAfter()).isEqualByComparingTo("-3.000");

        // Pemilik menutup review flag dengan catatan resolusi wajib
        StockReviewFlag resolved = service.resolveReviewFlag(OWNER, openFlags.getFirst().id(), "Sudah cek fisik gudang");
        assertThat(resolved.status()).isEqualTo("resolved");
        assertThat(resolved.resolutionNote()).isEqualTo("Sudah cek fisik gudang");

        // Daftar belanja kulakan manual (AC-INV-012): tidak menambah stok otomatis
        ShoppingListItem item = service.createShoppingListItem(
                OWNER, SEMBAKO_ID, 1L, new BigDecimal("2"), "karung", "Beli di agen Pasar Baru");
        assertThat(item.status()).isEqualTo("pending");
        ShoppingListItem purchased = service.updateShoppingListItem(
                OWNER, item.id(), null, false, null, false, null, "purchased");
        assertThat(purchased.status()).isEqualTo("purchased");

        // Isolasi unit usaha (AC-INV-001, AC-INV-017): produk GALON terpisah dari SEMBAKO
        InventoryPage<StockLevelView> galonStock = service.listStockLevels(GALON_ID, null, 1, 25);
        assertThat(galonStock.items()).extracting(StockLevelView::productId).containsExactly(2L);

        // Kasir dilarang pada operasi tulis & sensitif (AC-INV-015, CON-10)
        assertThatThrownBy(() -> service.createStockAdjustment(
                CASHIER, SEMBAKO_ID, 1L, null, "damaged", new BigDecimal("-1"), null, null, "Rusak"))
                .isInstanceOf(InventoryForbiddenException.class);
        assertThatThrownBy(() -> service.listLowStock(CASHIER, SEMBAKO_ID))
                .isInstanceOf(InventoryForbiddenException.class);
        assertThatThrownBy(() -> service.listShoppingList(CASHIER, SEMBAKO_ID, null))
                .isInstanceOf(InventoryForbiddenException.class);
    }

    private static final class StubMasterApi implements MasterApi {
        @Override
        public List<BusinessUnitSummary> listBusinessUnits() {
            return List.of(
                    new BusinessUnitSummary(SEMBAKO_ID, "SEMBAKO", "Toko Sembako", true),
                    new BusinessUnitSummary(GALON_ID, "GALON", "Air Galon", true),
                    new BusinessUnitSummary(LPG_ID, "LPG", "LPG 3 kg", true));
        }

        @Override
        public BusinessUnitSummary requireBusinessUnit(UUID businessUnitId) {
            return listBusinessUnits().stream()
                    .filter(u -> u.id().equals(businessUnitId))
                    .findFirst()
                    .orElseThrow(() -> new BusinessUnitNotFoundException(businessUnitId));
        }

        @Override
        public CategorySummary requireActiveCategoryInBusinessUnit(UUID businessUnitId, long categoryId) {
            return new CategorySummary(categoryId, businessUnitId, "Umum", true);
        }
    }

    private static final class StubProductApi implements ProductApi {
        private final List<ProductSummary> products = List.of(
                new ProductSummary(1L, SEMBAKO_ID, 1L, "BRS-1", null, "Beras Ramos", "kg",
                        new BigDecimal("10.000"), 12_000L, 14_500L, true, List.of()),
                new ProductSummary(2L, GALON_ID, 2L, "GLN-1", null, "Air Galon Isi Ulang", "galon",
                        new BigDecimal("5.000"), 4_000L, 6_000L, true, List.of()));

        @Override
        public ProductSummary requireProductInBusinessUnit(UUID businessUnitId, long productId) {
            return products.stream()
                    .filter(p -> p.id() == productId && p.businessUnitId().equals(businessUnitId))
                    .findFirst()
                    .orElseThrow(() -> new ProductNotFoundException(productId));
        }

        @Override
        public ProductSummary requireProduct(long productId) {
            return products.stream()
                    .filter(p -> p.id() == productId)
                    .findFirst()
                    .orElseThrow(() -> new ProductNotFoundException(productId));
        }

        @Override
        public List<ProductSummary> listProductsByBusinessUnit(UUID businessUnitId) {
            if (businessUnitId == null) {
                return products;
            }
            return products.stream().filter(p -> p.businessUnitId().equals(businessUnitId)).toList();
        }

        @Override
        public BigDecimal convertToBaseUnit(long productId, String unitName, BigDecimal quantity) {
            return quantity;
        }
    }

    private static final class RecordingAuditApi implements AuditApi {
        final List<AuditEntryCommand> entries = new ArrayList<>();

        @Override
        public void record(AuditEntryCommand command) {
            entries.add(command);
        }
    }

    private static final class InMemoryInventoryRepository implements InventoryRepository {
        private final AtomicLong batchSeq = new AtomicLong(1);
        private final AtomicLong movementSeq = new AtomicLong(1);
        private final AtomicLong adjustmentSeq = new AtomicLong(1);
        private final AtomicLong shoppingSeq = new AtomicLong(1);
        private final AtomicLong flagSeq = new AtomicLong(1);

        private final Map<Long, InventoryBatch> batches = new LinkedHashMap<>();
        private final List<StockMovement> movements = new ArrayList<>();
        private final List<StockAdjustment> adjustments = new ArrayList<>();
        private final Map<Long, ShoppingListItem> shoppingItems = new LinkedHashMap<>();
        private final Map<Long, StockReviewFlag> flags = new LinkedHashMap<>();

        @Override
        public InventoryBatch saveBatch(InventoryBatch batch, Instant now) {
            long id = batch.id() != null ? batch.id() : batchSeq.getAndIncrement();
            InventoryBatch saved = new InventoryBatch(
                    id, batch.businessUnitId(), batch.productId(), batch.receivedAt(),
                    batch.initialQty(), batch.remainingQty(), batch.unitCost(), batch.sellingPrice(),
                    batch.sourceType(), batch.sourceId(), batch.deficit(), batch.createdBy());
            batches.put(id, saved);
            return saved;
        }

        @Override
        public Optional<InventoryBatch> findBatchById(long batchId) {
            return Optional.ofNullable(batches.get(batchId));
        }

        @Override
        public List<InventoryBatch> findBatchesByProduct(long productId, boolean onlyRemaining) {
            return batches.values().stream()
                    .filter(b -> b.productId() == productId)
                    .filter(b -> !onlyRemaining || b.remainingQty().compareTo(BigDecimal.ZERO) > 0)
                    .sorted(Comparator.comparing(InventoryBatch::receivedAt).thenComparingLong(InventoryBatch::id))
                    .toList();
        }

        @Override
        public List<InventoryBatch> findAvailableBatches(UUID businessUnitId, long productId) {
            return batches.values().stream()
                    .filter(b -> b.businessUnitId().equals(businessUnitId) && b.productId() == productId)
                    .filter(b -> !b.deficit() && b.remainingQty().compareTo(BigDecimal.ZERO) > 0)
                    .sorted(Comparator.comparing(InventoryBatch::receivedAt).thenComparingLong(InventoryBatch::id))
                    .toList();
        }

        @Override
        public Map<Long, BigDecimal> sumRemainingQtyByProductIds(List<Long> productIds) {
            Map<Long, BigDecimal> map = new HashMap<>();
            for (InventoryBatch b : batches.values()) {
                if (productIds.contains(b.productId())) {
                    map.merge(b.productId(), b.remainingQty(), BigDecimal::add);
                }
            }
            return map;
        }

        @Override
        public BigDecimal sumRemainingQtyForProduct(UUID businessUnitId, long productId) {
            return batches.values().stream()
                    .filter(b -> b.businessUnitId().equals(businessUnitId) && b.productId() == productId)
                    .map(InventoryBatch::remainingQty)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        @Override
        public StockMovement appendMovement(StockMovement movement, Instant now) {
            StockMovement saved = new StockMovement(
                    movementSeq.getAndIncrement(), movement.businessUnitId(), movement.productId(),
                    movement.batchId(), movement.movementType(), movement.quantityChange(),
                    movement.sourceType(), movement.sourceId(), movement.occurredAt(),
                    movement.createdBy(), movement.note());
            movements.add(saved);
            return saved;
        }

        @Override
        public InventoryPage<StockMovement> findMovements(
                UUID businessUnitId, Long productId, String movementType,
                Instant fromInclusive, Instant toExclusive, int page, int perPage) {
            List<StockMovement> filtered = movements.stream()
                    .filter(m -> businessUnitId == null || m.businessUnitId().equals(businessUnitId))
                    .filter(m -> productId == null || m.productId() == productId)
                    .filter(m -> movementType == null || m.movementType().equals(movementType))
                    .sorted(Comparator.comparing(StockMovement::occurredAt).reversed()
                            .thenComparing(Comparator.comparingLong(StockMovement::id).reversed()))
                    .toList();
            return new InventoryPage<>(filtered, page, perPage, filtered.size());
        }

        @Override
        public StockAdjustment saveAdjustment(StockAdjustment adjustment, Instant now) {
            StockAdjustment saved = new StockAdjustment(
                    adjustmentSeq.getAndIncrement(), adjustment.businessUnitId(), adjustment.productId(),
                    adjustment.batchId(), adjustment.adjustmentType(), adjustment.quantityChange(),
                    adjustment.unitCost(), adjustment.reason(), adjustment.adjustedBy(), adjustment.adjustedAt());
            adjustments.add(saved);
            return saved;
        }

        @Override
        public InventoryPage<StockAdjustment> findAdjustments(
                UUID businessUnitId, Long productId, Instant fromInclusive, Instant toExclusive, int page, int perPage) {
            List<StockAdjustment> filtered = adjustments.stream()
                    .filter(a -> businessUnitId == null || a.businessUnitId().equals(businessUnitId))
                    .filter(a -> productId == null || a.productId() == productId)
                    .toList();
            return new InventoryPage<>(filtered, page, perPage, filtered.size());
        }

        @Override
        public ShoppingListItem createShoppingItem(
                UUID businessUnitId, long productId, BigDecimal plannedQty,
                String unitLabel, String note, long actorUserId, Instant now) {
            long id = shoppingSeq.getAndIncrement();
            ShoppingListItem item = new ShoppingListItem(
                    id, businessUnitId, productId, productId == 1L ? "Beras Ramos" : "Air Galon",
                    plannedQty, unitLabel, note, "pending");
            shoppingItems.put(id, item);
            return item;
        }

        @Override
        public Optional<ShoppingListItem> findShoppingItemById(long id) {
            return Optional.ofNullable(shoppingItems.get(id));
        }

        @Override
        public ShoppingListItem updateShoppingItem(
                long id, BigDecimal plannedQty, String unitLabel, String note, String status,
                long actorUserId, Instant now) {
            ShoppingListItem existing = shoppingItems.get(id);
            ShoppingListItem updated = new ShoppingListItem(
                    id, existing.businessUnitId(), existing.productId(), existing.productName(),
                    plannedQty, unitLabel, note, status);
            shoppingItems.put(id, updated);
            return updated;
        }

        @Override
        public List<ShoppingListItem> findShoppingItems(UUID businessUnitId, String status) {
            return shoppingItems.values().stream()
                    .filter(i -> businessUnitId == null || i.businessUnitId().equals(businessUnitId))
                    .filter(i -> status == null || i.status().equals(status))
                    .toList();
        }

        @Override
        public StockReviewFlag saveReviewFlag(StockReviewFlag flag, Instant now) {
            long id = flag.id() != null ? flag.id() : flagSeq.getAndIncrement();
            StockReviewFlag saved = new StockReviewFlag(
                    id, flag.businessUnitId(), flag.productId(), flag.saleId(), flag.stockAfter(),
                    flag.status(), flag.detectedAt(), flag.resolutionNote(), flag.resolvedBy(), flag.resolvedAt());
            flags.put(id, saved);
            return saved;
        }

        @Override
        public Optional<StockReviewFlag> findReviewFlagById(long id) {
            return Optional.ofNullable(flags.get(id));
        }

        @Override
        public List<StockReviewFlag> findReviewFlags(UUID businessUnitId, String status) {
            return flags.values().stream()
                    .filter(f -> businessUnitId == null || f.businessUnitId().equals(businessUnitId))
                    .filter(f -> status == null || f.status().equals(status))
                    .toList();
        }
    }
}
