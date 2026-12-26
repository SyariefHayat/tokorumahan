package com.tokorumahan.api.master;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.master.application.MasterService;
import com.tokorumahan.api.master.domain.BusinessUnit;
import com.tokorumahan.api.master.domain.Category;
import com.tokorumahan.api.master.domain.DuplicateCategoryException;
import com.tokorumahan.api.master.domain.MasterForbiddenException;
import com.tokorumahan.api.master.domain.MasterRepository;
import java.time.Clock;
import java.time.Instant;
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

class MasterServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID LPG_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private static final AuthenticatedSession OWNER =
            new AuthenticatedSession(1L, 10L, "pemilik", "Ibu Sari", "owner", true, false);
    private static final AuthenticatedSession CASHIER =
            new AuthenticatedSession(2L, 20L, "kasir", "Mbak Ani", "cashier", true, false);

    private InMemoryMasterRepository repository;
    private RecordingAuditApi auditApi;
    private MasterService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryMasterRepository();
        auditApi = new RecordingAuditApi();
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-23T03:00:00Z"), ZoneOffset.UTC);
        service = new MasterService(repository, auditApi, fixedClock);
    }

    @Test
    @Tag("REQ-F-PRD-007")
    @Tag("REQ-F-SAL-001")
    void listsExactThreeFixedBusinessUnits() {
        List<BusinessUnitSummary> units = service.listBusinessUnits();

        assertThat(units).extracting(BusinessUnitSummary::code)
                .containsExactly("SEMBAKO", "GALON", "LPG");
        assertThat(units).extracting(BusinessUnitSummary::id)
                .containsExactly(SEMBAKO_ID, GALON_ID, LPG_ID);
    }

    @Test
    @Tag("REQ-F-PRD-001")
    @Tag("REQ-F-PRD-007")
    void ownerManagesCategoriesWithAuditAndCashierWriteIsForbidden() {
        CategorySummary beras = service.createCategory(OWNER, SEMBAKO_ID, "  Beras & Bahan Pokok  ");
        assertThat(beras.name()).isEqualTo("Beras & Bahan Pokok");
        assertThat(beras.businessUnitId()).isEqualTo(SEMBAKO_ID);
        assertThat(beras.active()).isTrue();
        assertThat(auditApi.entries).hasSize(1);
        assertThat(auditApi.entries.getFirst().actorUserId()).isEqualTo(OWNER.userId());
        assertThat(auditApi.entries.getFirst().action()).isEqualTo("CATEGORY_CREATED");

        // Duplikat case-insensitive pada unit sama ditolak
        assertThatThrownBy(() -> service.createCategory(OWNER, SEMBAKO_ID, "beras & bahan pokok"))
                .isInstanceOf(DuplicateCategoryException.class);

        // Nama sama di unit berbeda tetap diperbolehkan (terpisah per unit)
        CategorySummary galonSameName = service.createCategory(OWNER, GALON_ID, "Beras & Bahan Pokok");
        assertThat(galonSameName.businessUnitId()).isEqualTo(GALON_ID);

        // Kasir dilarang membuat/mengubah kategori (CON-10)
        assertThatThrownBy(() -> service.createCategory(CASHIER, SEMBAKO_ID, "Minuman"))
                .isInstanceOf(MasterForbiddenException.class);
        assertThatThrownBy(() -> service.updateCategory(CASHIER, beras.id(), "Baru", false))
                .isInstanceOf(MasterForbiddenException.class);
    }

    @Test
    @Tag("REQ-F-PRD-001")
    @Tag("REQ-F-PRD-007")
    @Tag("REQ-NFR-CON-01")
    void enforcesActiveSameUnitCategoryBindingAndRejectsUnknownUnits() {
        CategorySummary sembakoCat = service.createCategory(OWNER, SEMBAKO_ID, "Beras");

        // Valid: kategori aktif pada unit yang sama
        CategorySummary verified = service.requireActiveCategoryInBusinessUnit(SEMBAKO_ID, sembakoCat.id());
        assertThat(verified.id()).isEqualTo(sembakoCat.id());

        // Ditolak: kategori berasal dari unit berbeda (CON-02, AC-MST-004)
        assertThatThrownBy(() -> service.requireActiveCategoryInBusinessUnit(GALON_ID, sembakoCat.id()))
                .isInstanceOf(InvalidCategoryReferenceException.class)
                .hasMessageContaining("unit usaha yang dipilih");

        // Nonaktifkan kategori -> ditolak untuk produk baru (AC-MST-004)
        service.updateCategory(OWNER, sembakoCat.id(), null, false);
        assertThatThrownBy(() -> service.requireActiveCategoryInBusinessUnit(SEMBAKO_ID, sembakoCat.id()))
                .isInstanceOf(InvalidCategoryReferenceException.class)
                .hasMessageContaining("tidak aktif");

        // Unit usaha tidak dikenal ditolak (AC-MST-005)
        UUID unknownUnit = UUID.fromString("00000000-0000-0000-0000-999999999999");
        assertThatThrownBy(() -> service.requireBusinessUnit(unknownUnit))
                .isInstanceOf(BusinessUnitNotFoundException.class);
    }

    @Test
    @Tag("REQ-F-PRD-007")
    void updatingBusinessUnitNamePreservesUuidAndCodeAndWritesAudit() {
        BusinessUnitSummary updated = service.updateBusinessUnit(OWNER, SEMBAKO_ID, "Warung Sembako Utama", null);

        assertThat(updated.id()).isEqualTo(SEMBAKO_ID);
        assertThat(updated.code()).isEqualTo("SEMBAKO");
        assertThat(updated.name()).isEqualTo("Warung Sembako Utama");
        assertThat(auditApi.entries).hasSize(1);
        assertThat(auditApi.entries.getFirst().action()).isEqualTo("BUSINESS_UNIT_UPDATED");
    }

    private static final class RecordingAuditApi implements AuditApi {
        private final List<AuditEntryCommand> entries = new ArrayList<>();

        @Override
        public void record(AuditEntryCommand command) {
            entries.add(command);
        }
    }

    private static final class InMemoryMasterRepository implements MasterRepository {
        private final Map<UUID, BusinessUnit> units = new LinkedHashMap<>();
        private final Map<Long, Category> categories = new LinkedHashMap<>();
        private final AtomicLong categorySeq = new AtomicLong(0);

        InMemoryMasterRepository() {
            units.put(SEMBAKO_ID, new BusinessUnit(SEMBAKO_ID, "SEMBAKO", "Toko Sembako", true));
            units.put(GALON_ID, new BusinessUnit(GALON_ID, "GALON", "Air Galon", true));
            units.put(LPG_ID, new BusinessUnit(LPG_ID, "LPG", "LPG 3 kg", true));
        }

        @Override
        public List<BusinessUnit> findAllBusinessUnits() {
            return List.copyOf(units.values());
        }

        @Override
        public Optional<BusinessUnit> findBusinessUnitById(UUID id) {
            return Optional.ofNullable(units.get(id));
        }

        @Override
        public BusinessUnit updateBusinessUnit(UUID id, String name, boolean active, long actorUserId, Instant now) {
            BusinessUnit existing = units.get(id);
            BusinessUnit updated = new BusinessUnit(existing.id(), existing.code(), name, active);
            units.put(id, updated);
            return updated;
        }

        @Override
        public List<Category> findCategories(UUID businessUnitId, boolean activeOnly) {
            return categories.values().stream()
                    .filter(c -> businessUnitId == null || c.belongsTo(businessUnitId))
                    .filter(c -> !activeOnly || c.active())
                    .toList();
        }

        @Override
        public Optional<Category> findCategoryById(long id) {
            return Optional.ofNullable(categories.get(id));
        }

        @Override
        public boolean existsCategoryByUnitAndNameIgnoreCase(
                UUID businessUnitId,
                String normalizedName,
                Long excludeCategoryId) {
            return categories.values().stream()
                    .filter(c -> c.belongsTo(businessUnitId))
                    .filter(c -> excludeCategoryId == null || !c.id().equals(excludeCategoryId))
                    .anyMatch(c -> c.name().equalsIgnoreCase(normalizedName));
        }

        @Override
        public Category createCategory(UUID businessUnitId, String name, long actorUserId, Instant now) {
            long id = categorySeq.incrementAndGet();
            Category created = new Category(id, businessUnitId, name, true);
            categories.put(id, created);
            return created;
        }

        @Override
        public Category updateCategory(long id, String name, boolean active, long actorUserId, Instant now) {
            Category existing = categories.get(id);
            Category updated = new Category(id, existing.businessUnitId(), name, active);
            categories.put(id, updated);
            return updated;
        }
    }
}
