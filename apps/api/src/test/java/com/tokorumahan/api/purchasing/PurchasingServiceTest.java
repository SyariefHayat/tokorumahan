package com.tokorumahan.api.purchasing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.inventory.AllocateStockCommand;
import com.tokorumahan.api.inventory.BatchAllocation;
import com.tokorumahan.api.inventory.InventoryApi;
import com.tokorumahan.api.inventory.InventoryBatchSummary;
import com.tokorumahan.api.inventory.ReceiveStockCommand;
import com.tokorumahan.api.inventory.ReverseSaleAllocationCommand;
import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.CategorySummary;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.ProductApi;
import com.tokorumahan.api.products.ProductNotFoundException;
import com.tokorumahan.api.products.ProductSummary;
import com.tokorumahan.api.products.ProductUnitDefinition;
import com.tokorumahan.api.purchasing.application.PurchasingService;
import com.tokorumahan.api.purchasing.domain.CreatePurchaseResult;
import com.tokorumahan.api.purchasing.domain.InvalidPurchaseInputException;
import com.tokorumahan.api.purchasing.domain.PurchasePage;
import com.tokorumahan.api.purchasing.domain.PurchaseRepository;
import com.tokorumahan.api.purchasing.domain.PurchasingForbiddenException;
import com.tokorumahan.api.purchasing.domain.StockPurchase;
import com.tokorumahan.api.purchasing.domain.StockPurchaseItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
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

class PurchasingServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static final AuthenticatedSession OWNER =
            new AuthenticatedSession(1L, 10L, "pemilik", "Ibu Sari", "owner", true, false);
    private static final AuthenticatedSession CASHIER =
            new AuthenticatedSession(2L, 20L, "kasir", "Mbak Ani", "cashier", true, false);

    private InMemoryPurchaseRepository repository;
    private RecordingInventoryApi inventoryApi;
    private RecordingAuditApi auditApi;
    private List<Object> publishedEvents;
    private PurchasingService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPurchaseRepository();
        inventoryApi = new RecordingInventoryApi();
        auditApi = new RecordingAuditApi();
        publishedEvents = new ArrayList<>();
        ApplicationEventPublisher publisher = publishedEvents::add;
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-23T06:00:00Z"), ZoneOffset.UTC);
        service = new PurchasingService(
                repository, new StubMasterApi(), new StubProductApi(), inventoryApi, auditApi, publisher, fixedClock);
    }

    @Test
    @Tag("REQ-F-INV-002")
    @Tag("REQ-F-INV-003")
    @Tag("REQ-F-INV-004")
    @Tag("REQ-F-PRD-005")
    void convertsRiceKarungToKgReceivesBatchInInvAndSupportsIdempotentRetry() {
        UUID clientUuid = UUID.fromString("11111111-1111-1111-1111-111111111111");
        CreatePurchaseResult created = service.createStockPurchase(
                OWNER,
                SEMBAKO_ID,
                clientUuid,
                LocalDate.of(2026, 12, 23),
                true,
                "Kulakan beras 2 karung",
                List.of(new PurchasingService.PurchaseItemInput(
                        1L, "karung", new BigDecimal("2"), 1_200_000L, 14_500L)));

        assertThat(created.idempotentReplay()).isFalse();
        assertThat(created.purchase().totalCost()).isEqualTo(1_200_000L);
        assertThat(created.purchase().paidFromCash()).isTrue();
        assertThat(created.purchase().paymentStatus()).isEqualTo("paid");
        assertThat(created.purchase().items()).hasSize(1);

        // 2 karung * 50 kg = 100.000 kg; unit_cost = 1.200.000 / 100 = 12.000,00 / kg
        StockPurchaseItem item = created.purchase().items().getFirst();
        assertThat(item.quantityBase()).isEqualByComparingTo("100.000");
        assertThat(item.factorToBase()).isEqualByComparingTo("50.000");
        assertThat(item.unitCost()).isEqualByComparingTo("12000.00");
        assertThat(item.batchId()).isNotNull();

        // INV receiveStock dipanggil tepat sekali
        assertThat(inventoryApi.received).hasSize(1);
        assertThat(inventoryApi.received.getFirst().quantityBase()).isEqualByComparingTo("100.000");
        assertThat(inventoryApi.received.getFirst().sellingPrice()).isEqualTo(14_500L);

        // paid_from_cash = true -> menerbitkan StockPurchasePaidEvent untuk FIN
        assertThat(publishedEvents).hasSize(1);
        assertThat(publishedEvents.getFirst()).isInstanceOf(StockPurchasePaidEvent.class);

        // Retry dengan client_uuid sama -> idempoten, tidak membuat pembelian atau batch ganda (CON-08)
        CreatePurchaseResult replay = service.createStockPurchase(
                OWNER,
                SEMBAKO_ID,
                clientUuid,
                LocalDate.of(2026, 12, 23),
                true,
                "Kulakan beras 2 karung",
                List.of(new PurchasingService.PurchaseItemInput(
                        1L, "karung", new BigDecimal("2"), 1_200_000L, 14_500L)));
        assertThat(replay.idempotentReplay()).isTrue();
        assertThat(replay.purchase().id()).isEqualTo(created.purchase().id());
        assertThat(inventoryApi.received).hasSize(1);
    }

    @Test
    @Tag("REQ-F-INV-002")
    @Tag("REQ-F-INV-003")
    @Tag("REQ-F-INV-014")
    void recordsUnpaidPurchaseWithoutCashEventAndRejectsUnknownUnitOrCrossUnitProduct() {
        // Pembelian belum dibayar (paid_from_cash = false) -> stok tetap diterima INV, TIDAK ada event kas (AC-PUR-004)
        CreatePurchaseResult unpaid = service.createStockPurchase(
                OWNER,
                SEMBAKO_ID,
                null,
                LocalDate.of(2026, 12, 23),
                false,
                "Tempo 7 hari",
                List.of(new PurchasingService.PurchaseItemInput(
                        1L, null, new BigDecimal("10"), 125_000L, 15_000L)));

        assertThat(unpaid.purchase().paymentStatus()).isEqualTo("unpaid");
        assertThat(inventoryApi.received).hasSize(1);
        assertThat(publishedEvents).isEmpty();

        // Riwayat pembelian produk dapat ditelusuri (AC-PUR-003)
        PurchasePage<StockPurchaseItem> history = service.listProductPurchaseHistory(OWNER, 1L, 1, 25);
        assertThat(history.total()).isEqualTo(1);
        assertThat(history.items().getFirst().unitCost()).isEqualByComparingTo("12500.00");

        // Satuan tidak terdaftar ditolak tanpa memanggil INV (AC-PUR-002)
        assertThatThrownBy(() -> service.createStockPurchase(
                OWNER, SEMBAKO_ID, null, LocalDate.of(2026, 12, 23), false, null,
                List.of(new PurchasingService.PurchaseItemInput(
                        1L, "dus", BigDecimal.ONE, 100_000L, 15_000L))))
                .isInstanceOf(InvalidPurchaseInputException.class);
        assertThat(inventoryApi.received).hasSize(1);

        // Produk lintas unit ditolak
        assertThatThrownBy(() -> service.createStockPurchase(
                OWNER, GALON_ID, null, LocalDate.of(2026, 12, 23), false, null,
                List.of(new PurchasingService.PurchaseItemInput(
                        1L, null, BigDecimal.ONE, 10_000L, 15_000L))))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    @Tag("REQ-F-INV-015")
    void forbidsCashierFromRecordingOrViewingPurchases() {
        assertThatThrownBy(() -> service.createStockPurchase(
                CASHIER, SEMBAKO_ID, null, LocalDate.of(2026, 12, 23), false, null,
                List.of(new PurchasingService.PurchaseItemInput(
                        1L, null, BigDecimal.ONE, 12_000L, 14_500L))))
                .isInstanceOf(PurchasingForbiddenException.class);
        assertThatThrownBy(() -> service.listStockPurchases(CASHIER, SEMBAKO_ID, null, null, 1, 25))
                .isInstanceOf(PurchasingForbiddenException.class);
        assertThatThrownBy(() -> service.listProductPurchaseHistory(CASHIER, 1L, 1, 25))
                .isInstanceOf(PurchasingForbiddenException.class);
    }

    private static final class StubMasterApi implements MasterApi {
        @Override
        public List<BusinessUnitSummary> listBusinessUnits() {
            return List.of(
                    new BusinessUnitSummary(SEMBAKO_ID, "SEMBAKO", "Toko Sembako", true),
                    new BusinessUnitSummary(GALON_ID, "GALON", "Air Galon", true));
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
            return new CategorySummary(categoryId, businessUnitId, "Beras", true);
        }
    }

    private static final class StubProductApi implements ProductApi {
        private final ProductSummary beras = new ProductSummary(
                1L, SEMBAKO_ID, 1L, "BRS-1", null, "Beras Ramos", "kg",
                new BigDecimal("10.000"), 12_000L, 14_500L, true,
                List.of(new ProductUnitDefinition("karung", new BigDecimal("50.000"))));

        @Override
        public ProductSummary requireProductInBusinessUnit(UUID businessUnitId, long productId) {
            if (productId == 1L && SEMBAKO_ID.equals(businessUnitId)) {
                return beras;
            }
            throw new ProductNotFoundException(productId);
        }

        @Override
        public ProductSummary requireProduct(long productId) {
            if (productId == 1L) {
                return beras;
            }
            throw new ProductNotFoundException(productId);
        }

        @Override
        public List<ProductSummary> listProductsByBusinessUnit(UUID businessUnitId) {
            return SEMBAKO_ID.equals(businessUnitId) ? List.of(beras) : List.of();
        }

        @Override
        public BigDecimal convertToBaseUnit(long productId, String unitName, BigDecimal quantity) {
            if ("kg".equalsIgnoreCase(unitName)) {
                return quantity.setScale(3, RoundingMode.HALF_UP);
            }
            if ("karung".equalsIgnoreCase(unitName)) {
                return quantity.multiply(new BigDecimal("50")).setScale(3, RoundingMode.HALF_UP);
            }
            throw new IllegalArgumentException("Satuan tidak dikenal: " + unitName);
        }
    }

    private static final class RecordingInventoryApi implements InventoryApi {
        private final AtomicLong batchSeq = new AtomicLong(100);
        final List<ReceiveStockCommand> received = new ArrayList<>();

        @Override
        public InventoryBatchSummary receiveStock(ReceiveStockCommand command) {
            received.add(command);
            return new InventoryBatchSummary(
                    batchSeq.getAndIncrement(),
                    command.businessUnitId(),
                    command.productId(),
                    command.receivedAt(),
                    command.quantityBase(),
                    command.quantityBase(),
                    command.unitCost(),
                    command.sellingPrice(),
                    command.sourceType(),
                    false);
        }

        @Override
        public List<BatchAllocation> allocateStock(AllocateStockCommand command) {
            return List.of();
        }

        @Override
        public void reverseSaleAllocation(ReverseSaleAllocationCommand command) {}

        @Override
        public List<InventoryBatchSummary> listProductBatches(long productId, boolean onlyRemaining) {
            return List.of();
        }

        @Override
        public int countLowOrEmptyStock(UUID businessUnitId) {
            return 0;
        }
    }

    private static final class RecordingAuditApi implements AuditApi {
        final List<AuditEntryCommand> entries = new ArrayList<>();

        @Override
        public void record(AuditEntryCommand command) {
            entries.add(command);
        }
    }

    private static final class InMemoryPurchaseRepository implements PurchaseRepository {
        private final AtomicLong purchaseSeq = new AtomicLong(1);
        private final AtomicLong itemSeq = new AtomicLong(1);
        private final Map<Long, StockPurchase> purchases = new LinkedHashMap<>();

        @Override
        public Optional<StockPurchase> findByClientUuid(UUID clientUuid) {
            return purchases.values().stream()
                    .filter(p -> clientUuid.equals(p.clientUuid()))
                    .findFirst();
        }

        @Override
        public Optional<StockPurchase> findById(long purchaseId) {
            return Optional.ofNullable(purchases.get(purchaseId));
        }

        @Override
        public StockPurchase createHeader(
                UUID businessUnitId, UUID clientUuid, LocalDate purchaseDate,
                long totalCost, boolean paidFromCash, String paymentStatus,
                String note, long createdBy, Instant now) {
            long id = purchaseSeq.getAndIncrement();
            StockPurchase header = new StockPurchase(
                    id, businessUnitId, clientUuid, purchaseDate, totalCost,
                    paidFromCash, paymentStatus, note, List.of(), createdBy);
            purchases.put(id, header);
            return header;
        }

        @Override
        public List<StockPurchaseItem> saveItems(long purchaseId, List<StockPurchaseItem> items, Instant now) {
            List<StockPurchaseItem> saved = items.stream()
                    .map(i -> new StockPurchaseItem(
                            itemSeq.getAndIncrement(), purchaseId, i.businessUnitId(), i.productId(),
                            i.productName(), i.quantityPurchased(), i.unitName(), i.factorToBase(),
                            i.quantityBase(), i.lineCost(), i.unitCost(), i.sellingPrice(),
                            i.batchId(), i.purchaseDate()))
                    .toList();
            StockPurchase existing = purchases.get(purchaseId);
            purchases.put(purchaseId, new StockPurchase(
                    existing.id(), existing.businessUnitId(), existing.clientUuid(), existing.purchaseDate(),
                    existing.totalCost(), existing.paidFromCash(), existing.paymentStatus(), existing.note(),
                    saved, existing.createdBy()));
            return saved;
        }

        @Override
        public PurchasePage<StockPurchase> findPurchases(
                UUID businessUnitId, LocalDate from, LocalDate to, int page, int perPage) {
            List<StockPurchase> list = purchases.values().stream()
                    .filter(p -> businessUnitId == null || p.businessUnitId().equals(businessUnitId))
                    .toList();
            return new PurchasePage<>(list, page, perPage, list.size());
        }

        @Override
        public PurchasePage<StockPurchaseItem> findProductPurchaseHistory(long productId, int page, int perPage) {
            List<StockPurchaseItem> list = purchases.values().stream()
                    .flatMap(p -> p.items().stream())
                    .filter(i -> i.productId() == productId)
                    .toList();
            return new PurchasePage<>(list, page, perPage, list.size());
        }

        @Override
        public long sumTotalCost(UUID businessUnitId, LocalDate from, LocalDate to) {
            return purchases.values().stream()
                    .filter(p -> businessUnitId == null || p.businessUnitId().equals(businessUnitId))
                    .mapToLong(StockPurchase::totalCost)
                    .sum();
        }
    }
}
