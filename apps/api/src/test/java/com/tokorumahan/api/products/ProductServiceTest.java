package com.tokorumahan.api.products;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.CategorySummary;
import com.tokorumahan.api.master.InvalidCategoryReferenceException;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.application.ProductService;
import com.tokorumahan.api.products.domain.DuplicateProductException;
import com.tokorumahan.api.products.domain.InvalidProductInputException;
import com.tokorumahan.api.products.domain.PageResult;
import com.tokorumahan.api.products.domain.PriceHistoryEntry;
import com.tokorumahan.api.products.domain.Product;
import com.tokorumahan.api.products.domain.ProductForbiddenException;
import com.tokorumahan.api.products.domain.ProductNotFoundException;
import com.tokorumahan.api.products.domain.ProductRepository;
import com.tokorumahan.api.products.domain.ProductSearchFilter;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class ProductServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID LPG_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private static final AuthenticatedSession OWNER =
            new AuthenticatedSession(1L, 10L, "pemilik", "Ibu Sari", "owner", true, false);
    private static final AuthenticatedSession CASHIER =
            new AuthenticatedSession(2L, 20L, "kasir", "Mbak Ani", "cashier", true, false);

    private InMemoryProductRepository repository;
    private StubMasterApi masterApi;
    private RecordingAuditApi auditApi;
    private ProductService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryProductRepository();
        masterApi = new StubMasterApi();
        auditApi = new RecordingAuditApi();
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-23T04:00:00Z"), ZoneOffset.UTC);
        service = new ProductService(repository, masterApi, auditApi, fixedClock);
    }

    @Test
    @Tag("REQ-F-PRD-001")
    @Tag("REQ-F-PRD-002")
    @Tag("REQ-F-PRD-003")
    @Tag("REQ-F-PRD-005")
    void createsProductWithUnitsRecordsInitialPriceHistoryAndConvertsRiceKarungToKg() {
        Product beras = service.createProduct(
                OWNER,
                SEMBAKO_ID,
                1L,
                "BRS-01",
                "8991234567890",
                "  Beras Ramos 5kg  ",
                "kg",
                new BigDecimal("10"),
                12_000L,
                14_500L,
                List.of(new ProductUnitDefinition("karung", new BigDecimal("50"))));

        assertThat(beras.id()).isNotNull();
        assertThat(beras.name()).isEqualTo("Beras Ramos 5kg");
        assertThat(beras.baseUnit()).isEqualTo("kg");
        assertThat(beras.minStock()).isEqualByComparingTo("10.000");
        assertThat(beras.currentCostPrice()).isEqualTo(12_000L);
        assertThat(beras.currentSellingPrice()).isEqualTo(14_500L);
        assertThat(beras.units()).hasSize(1);
        assertThat(beras.units().getFirst().unitName()).isEqualTo("karung");

        // Konversi satuan pembelian ke satuan dasar (AC-PRD-004: 1 karung -> 50.000 kg)
        BigDecimal converted = service.convertToBaseUnit(beras.id(), "karung", BigDecimal.ONE);
        assertThat(converted).isEqualByComparingTo("50.000");
        BigDecimal baseConverted = service.convertToBaseUnit(beras.id(), "kg", new BigDecimal("2.5"));
        assertThat(baseConverted).isEqualByComparingTo("2.500");

        // Riwayat harga awal append-only tercatat (AC-PRD-005)
        PageResult<PriceHistoryEntry> history = service.listPriceHistory(OWNER, beras.id(), 1, 25);
        assertThat(history.total()).isEqualTo(1);
        assertThat(history.items().getFirst().oldCostPrice()).isNull();
        assertThat(history.items().getFirst().newCostPrice()).isEqualTo(12_000L);
        assertThat(history.items().getFirst().oldSellingPrice()).isNull();
        assertThat(history.items().getFirst().newSellingPrice()).isEqualTo(14_500L);
        assertThat(history.items().getFirst().changedBy()).isEqualTo(OWNER.userId());

        // Audit log tercatat (CON-12)
        assertThat(auditApi.entries).hasSize(1);
        assertThat(auditApi.entries.getFirst().action()).isEqualTo("PRODUCT_CREATED");
    }

    @Test
    @Tag("REQ-F-PRD-001")
    @Tag("REQ-F-PRD-007")
    void enforcesBusinessUnitAndActiveSameUnitCategoryAndUniquenessPerUnit() {
        Product beras = service.createProduct(
                OWNER, SEMBAKO_ID, 1L, "BRS-01", "8990001", "Beras Ramos", "kg",
                BigDecimal.ZERO, 12_000L, 14_000L, List.of());

        // Duplikat nama / kode / barcode dalam unit yang sama ditolak (AC-PRD-002)
        assertThatThrownBy(() -> service.createProduct(
                OWNER, SEMBAKO_ID, 1L, "BRS-02", "8990002", "beras ramos", "kg",
                BigDecimal.ZERO, 12_000L, 14_000L, List.of()))
                .isInstanceOf(DuplicateProductException.class);
        assertThatThrownBy(() -> service.createProduct(
                OWNER, SEMBAKO_ID, 1L, "brs-01", "8990003", "Beras Pandan", "kg",
                BigDecimal.ZERO, 12_000L, 14_000L, List.of()))
                .isInstanceOf(DuplicateProductException.class);
        assertThatThrownBy(() -> service.createProduct(
                OWNER, SEMBAKO_ID, 1L, "BRS-03", "8990001", "Beras Pulen", "kg",
                BigDecimal.ZERO, 12_000L, 14_000L, List.of()))
                .isInstanceOf(DuplicateProductException.class);

        // Nama / kode / barcode sama pada unit usaha berbeda tetap diizinkan (CON-02)
        Product galonCopy = service.createProduct(
                OWNER, GALON_ID, 2L, "BRS-01", "8990001", "Beras Ramos", "galon",
                BigDecimal.ZERO, 15_000L, 18_000L, List.of());
        assertThat(galonCopy.businessUnitId()).isEqualTo(GALON_ID);

        // Kategori lintas unit ditolak (AC-PRD-001)
        assertThatThrownBy(() -> service.createProduct(
                OWNER, SEMBAKO_ID, 2L, null, null, "Gula Pasir", "kg",
                BigDecimal.ZERO, 13_000L, 15_000L, List.of()))
                .isInstanceOf(InvalidCategoryReferenceException.class);

        // Kategori nonaktif ditolak
        assertThatThrownBy(() -> service.createProduct(
                OWNER, SEMBAKO_ID, 99L, null, null, "Gula Merah", "kg",
                BigDecimal.ZERO, 13_000L, 15_000L, List.of()))
                .isInstanceOf(InvalidCategoryReferenceException.class);

        // Unit usaha tidak ditemukan ditolak
        UUID unknownUnit = UUID.fromString("00000000-0000-0000-0000-999999999999");
        assertThatThrownBy(() -> service.createProduct(
                OWNER, unknownUnit, null, null, null, "Produk X", "pcs",
                BigDecimal.ZERO, 1_000L, 2_000L, List.of()))
                .isInstanceOf(BusinessUnitNotFoundException.class);

        // Public API requireProductInBusinessUnit menolak produk lintas unit
        assertThatThrownBy(() -> service.requireProductInBusinessUnit(GALON_ID, beras.id()))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    @Tag("REQ-F-PRD-005")
    @Tag("REQ-F-PRD-006")
    @Tag("REQ-F-PRD-009")
    @Tag("REQ-F-PRD-010")
    void updatesPriceAppendsHistoryDeactivatesWithoutDeleteAndFiltersForCashier() {
        Product gula = service.createProduct(
                OWNER, SEMBAKO_ID, 1L, "GLA-01", "8991111", "Gula Pasir", "kg",
                new BigDecimal("5"), 14_000L, 16_000L, List.of());

        // Update harga -> append price history + audit PRODUCT_PRICE_UPDATED
        Product repriced = service.updateProduct(
                OWNER, gula.id(),
                false, null, false, null, false, null,
                null, null, 14_500L, 17_000L, null);
        assertThat(repriced.currentCostPrice()).isEqualTo(14_500L);
        assertThat(repriced.currentSellingPrice()).isEqualTo(17_000L);

        PageResult<PriceHistoryEntry> history = service.listPriceHistory(OWNER, gula.id(), 1, 25);
        assertThat(history.total()).isEqualTo(2);
        PriceHistoryEntry latest = history.items().getFirst();
        assertThat(latest.oldCostPrice()).isEqualTo(14_000L);
        assertThat(latest.newCostPrice()).isEqualTo(14_500L);
        assertThat(latest.oldSellingPrice()).isEqualTo(16_000L);
        assertThat(latest.newSellingPrice()).isEqualTo(17_000L);

        // Nonaktifkan produk (CON-04: tidak ada delete permanen)
        Product deactivated = service.updateProduct(
                OWNER, gula.id(),
                false, null, false, null, false, null,
                null, null, null, null, false);
        assertThat(deactivated.active()).isFalse();

        // Kasir default hanya melihat produk aktif (AC-PRD-009)
        PageResult<Product> cashierList = service.searchProducts(
                CASHIER, SEMBAKO_ID, null, null, null, null, 1, 25);
        assertThat(cashierList.items()).isEmpty();

        // Pemilik tanpa filter melihat semua produk termasuk yang nonaktif
        PageResult<Product> ownerList = service.searchProducts(
                OWNER, SEMBAKO_ID, null, null, null, null, 1, 25);
        assertThat(ownerList.items()).hasSize(1);
    }

    @Test
    @Tag("REQ-F-PRD-002")
    @Tag("REQ-F-PRD-008")
    @Tag("REQ-NFR-SEC-02")
    void rejectsInvalidUnitsAndForbidsCashierWriteOrPriceHistory() {
        Product beras = service.createProduct(
                OWNER, SEMBAKO_ID, 1L, null, null, "Beras Pulen", "kg",
                BigDecimal.ZERO, 12_000L, 14_000L, List.of());

        // Faktor <= 0 atau sama dengan satuan dasar ditolak (AC-PRD-004)
        assertThatThrownBy(() -> service.replaceProductUnits(
                OWNER, beras.id(), List.of(new ProductUnitDefinition("karung", BigDecimal.ZERO))))
                .isInstanceOf(InvalidProductInputException.class);
        assertThatThrownBy(() -> service.replaceProductUnits(
                OWNER, beras.id(), List.of(new ProductUnitDefinition("KG", new BigDecimal("1")))))
                .isInstanceOf(InvalidProductInputException.class);

        // Kasir dilarang membuat, mengubah, mengatur satuan, atau membaca riwayat harga (AC-PRD-008, CON-10)
        assertThatThrownBy(() -> service.createProduct(
                CASHIER, SEMBAKO_ID, 1L, null, null, "Minyak", "liter",
                BigDecimal.ZERO, 14_000L, 16_000L, List.of()))
                .isInstanceOf(ProductForbiddenException.class);
        assertThatThrownBy(() -> service.updateProduct(
                CASHIER, beras.id(), false, null, false, null, false, null,
                "Baru", null, null, null, null))
                .isInstanceOf(ProductForbiddenException.class);
        assertThatThrownBy(() -> service.replaceProductUnits(
                CASHIER, beras.id(), List.of(new ProductUnitDefinition("karung", new BigDecimal("50")))))
                .isInstanceOf(ProductForbiddenException.class);
        assertThatThrownBy(() -> service.listPriceHistory(CASHIER, beras.id(), 1, 25))
                .isInstanceOf(ProductForbiddenException.class);
    }

    private static final class StubMasterApi implements MasterApi {
        @Override
        public List<BusinessUnitSummary> listBusinessUnits() {
            return List.of(
                    new BusinessUnitSummary(SEMBAKO_ID, "SEMBAKO", "Sembako", true),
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
            if (categoryId == 1L && SEMBAKO_ID.equals(businessUnitId)) {
                return new CategorySummary(1L, SEMBAKO_ID, "Beras", true);
            }
            if (categoryId == 2L && GALON_ID.equals(businessUnitId)) {
                return new CategorySummary(2L, GALON_ID, "Air Mineral", true);
            }
            if (categoryId == 99L && SEMBAKO_ID.equals(businessUnitId)) {
                throw new InvalidCategoryReferenceException("Kategori tidak aktif.");
            }
            throw new InvalidCategoryReferenceException("Kategori tidak ditemukan pada unit usaha yang dipilih.");
        }
    }

    private static final class RecordingAuditApi implements AuditApi {
        final List<AuditEntryCommand> entries = new ArrayList<>();

        @Override
        public void record(AuditEntryCommand command) {
            entries.add(command);
        }
    }

    private static final class InMemoryProductRepository implements ProductRepository {
        private final AtomicLong productSeq = new AtomicLong(1);
        private final AtomicLong historySeq = new AtomicLong(1);
        private final Map<Long, Product> products = new LinkedHashMap<>();
        private final List<PriceHistoryEntry> history = new ArrayList<>();

        @Override
        public Optional<Product> findById(long productId) {
            return Optional.ofNullable(products.get(productId));
        }

        @Override
        public PageResult<Product> search(ProductSearchFilter filter) {
            List<Product> filtered = products.values().stream()
                    .filter(p -> filter.businessUnitId() == null || p.businessUnitId().equals(filter.businessUnitId()))
                    .filter(p -> filter.categoryId() == null || filter.categoryId().equals(p.categoryId()))
                    .filter(p -> filter.barcode() == null
                            || (p.barcode() != null && p.barcode().equalsIgnoreCase(filter.barcode())))
                    .filter(p -> filter.active() == null || p.active() == filter.active())
                    .filter(p -> {
                        if (filter.query() == null) {
                            return true;
                        }
                        String q = filter.query().toLowerCase(Locale.ROOT);
                        return p.name().toLowerCase(Locale.ROOT).contains(q)
                                || (p.code() != null && p.code().toLowerCase(Locale.ROOT).contains(q))
                                || (p.barcode() != null && p.barcode().toLowerCase(Locale.ROOT).contains(q));
                    })
                    .sorted(Comparator.comparing(Product::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            int from = Math.min((filter.page() - 1) * filter.perPage(), filtered.size());
            int to = Math.min(from + filter.perPage(), filtered.size());
            return new PageResult<>(filtered.subList(from, to), filter.page(), filter.perPage(), filtered.size());
        }

        @Override
        public boolean existsDuplicateName(UUID businessUnitId, String name, Long excludeProductId) {
            return products.values().stream()
                    .filter(p -> p.businessUnitId().equals(businessUnitId))
                    .filter(p -> excludeProductId == null || !p.id().equals(excludeProductId))
                    .anyMatch(p -> p.name().equalsIgnoreCase(name));
        }

        @Override
        public boolean existsDuplicateCode(UUID businessUnitId, String code, Long excludeProductId) {
            return products.values().stream()
                    .filter(p -> p.businessUnitId().equals(businessUnitId))
                    .filter(p -> excludeProductId == null || !p.id().equals(excludeProductId))
                    .anyMatch(p -> p.code() != null && p.code().equalsIgnoreCase(code));
        }

        @Override
        public boolean existsDuplicateBarcode(UUID businessUnitId, String barcode, Long excludeProductId) {
            return products.values().stream()
                    .filter(p -> p.businessUnitId().equals(businessUnitId))
                    .filter(p -> excludeProductId == null || !p.id().equals(excludeProductId))
                    .anyMatch(p -> p.barcode() != null && p.barcode().equalsIgnoreCase(barcode));
        }

        @Override
        public Product createProduct(Product product, long actorUserId, Instant now) {
            long id = productSeq.getAndIncrement();
            Product saved = new Product(
                    id, product.businessUnitId(), product.categoryId(), product.code(), product.barcode(),
                    product.name(), product.baseUnit(), product.minStock(), product.currentCostPrice(),
                    product.currentSellingPrice(), product.active(), product.units());
            products.put(id, saved);
            return saved;
        }

        @Override
        public Product updateProduct(Product product, long actorUserId, Instant now) {
            products.put(product.id(), product);
            return product;
        }

        @Override
        public List<ProductUnitDefinition> replaceUnits(long productId, List<ProductUnitDefinition> units, Instant now) {
            Product existing = products.get(productId);
            Product updated = new Product(
                    existing.id(), existing.businessUnitId(), existing.categoryId(), existing.code(), existing.barcode(),
                    existing.name(), existing.baseUnit(), existing.minStock(), existing.currentCostPrice(),
                    existing.currentSellingPrice(), existing.active(), List.copyOf(units));
            products.put(productId, updated);
            return updated.units();
        }

        @Override
        public void appendPriceHistory(PriceHistoryEntry entry) {
            PriceHistoryEntry saved = new PriceHistoryEntry(
                    historySeq.getAndIncrement(), entry.productId(), entry.oldCostPrice(), entry.newCostPrice(),
                    entry.oldSellingPrice(), entry.newSellingPrice(), entry.changedBy(), entry.changedAt());
            history.add(saved);
        }

        @Override
        public PageResult<PriceHistoryEntry> findPriceHistory(long productId, int page, int perPage) {
            List<PriceHistoryEntry> items = history.stream()
                    .filter(h -> h.productId() == productId)
                    .sorted(Comparator.comparing(PriceHistoryEntry::changedAt).reversed()
                            .thenComparing(Comparator.comparingLong(PriceHistoryEntry::id).reversed()))
                    .toList();
            int from = Math.min((page - 1) * perPage, items.size());
            int to = Math.min(from + perPage, items.size());
            return new PageResult<>(items.subList(from, to), page, perPage, items.size());
        }
    }
}
