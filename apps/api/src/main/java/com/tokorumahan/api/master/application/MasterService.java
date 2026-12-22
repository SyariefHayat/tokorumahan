package com.tokorumahan.api.master.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.CategorySummary;
import com.tokorumahan.api.master.InvalidCategoryReferenceException;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.master.domain.BusinessUnit;
import com.tokorumahan.api.master.domain.Category;
import com.tokorumahan.api.master.domain.CategoryNotFoundException;
import com.tokorumahan.api.master.domain.DuplicateCategoryException;
import com.tokorumahan.api.master.domain.InvalidMasterInputException;
import com.tokorumahan.api.master.domain.MasterForbiddenException;
import com.tokorumahan.api.master.domain.MasterRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi data induk tiga unit usaha tetap dan pengelolaan kategori per unit
 * dengan penegakan RBAC Pemilik, validasi keterikatan unit, dan jejak audit (CON-02, CON-10, CON-12).
 */
@Service
public class MasterService implements MasterApi {

    private final MasterRepository masterRepository;
    private final AuditApi auditApi;
    private final Clock clock;

    public MasterService(MasterRepository masterRepository, AuditApi auditApi, Clock clock) {
        this.masterRepository = masterRepository;
        this.auditApi = auditApi;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusinessUnitSummary> listBusinessUnits() {
        return masterRepository.findAllBusinessUnits().stream()
                .map(MasterService::toUnitSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BusinessUnitSummary requireBusinessUnit(UUID businessUnitId) {
        if (businessUnitId == null) {
            throw new InvalidMasterInputException(
                    "Unit usaha wajib dipilih.",
                    Map.of("business_unit_id", "Unit usaha wajib dipilih."));
        }
        BusinessUnit unit = masterRepository.findBusinessUnitById(businessUnitId)
                .orElseThrow(() -> new BusinessUnitNotFoundException(businessUnitId));
        return toUnitSummary(unit);
    }

    @Override
    @Transactional(readOnly = true)
    public CategorySummary requireActiveCategoryInBusinessUnit(UUID businessUnitId, long categoryId) {
        requireBusinessUnit(businessUnitId);
        Category category = masterRepository.findCategoryById(categoryId)
                .orElseThrow(() -> new InvalidCategoryReferenceException("Kategori tidak ditemukan."));

        if (!category.belongsTo(businessUnitId)) {
            throw new InvalidCategoryReferenceException(
                    "Kategori tidak berasal dari unit usaha yang dipilih.");
        }
        if (!category.active()) {
            throw new InvalidCategoryReferenceException(
                    "Kategori tidak aktif dan tidak dapat digunakan untuk produk baru.");
        }

        return toCategorySummary(category);
    }

    @Transactional
    public BusinessUnitSummary updateBusinessUnit(
            AuthenticatedSession actor,
            UUID businessUnitId,
            String rawName,
            Boolean active) {
        requireOwner(actor);

        if (rawName == null && active == null) {
            throw new InvalidMasterInputException(
                    "Minimal satu perubahan (nama atau status aktif) harus diisi.",
                    Map.of("name", "Isi nama unit usaha atau status aktif yang ingin diperbarui."));
        }

        BusinessUnit existing = masterRepository.findBusinessUnitById(businessUnitId)
                .orElseThrow(() -> new BusinessUnitNotFoundException(businessUnitId));

        String nextName = rawName != null ? normalizeName(rawName, "Nama unit usaha wajib diisi (1-100 karakter).") : existing.name();
        boolean nextActive = active != null ? active : existing.active();
        Instant now = clock.instant();

        BusinessUnit updated = masterRepository.updateBusinessUnit(
                businessUnitId,
                nextName,
                nextActive,
                actor.userId(),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                updated.id(),
                "BUSINESS_UNIT_UPDATED",
                "business_unit",
                updated.id().toString(),
                unitStateJson(existing),
                unitStateJson(updated),
                null));

        return toUnitSummary(updated);
    }

    @Transactional(readOnly = true)
    public List<CategorySummary> listCategories(UUID businessUnitId, boolean activeOnly) {
        if (businessUnitId != null) {
            requireBusinessUnit(businessUnitId);
        }
        return masterRepository.findCategories(businessUnitId, activeOnly).stream()
                .map(MasterService::toCategorySummary)
                .toList();
    }

    @Transactional
    public CategorySummary createCategory(
            AuthenticatedSession actor,
            UUID businessUnitId,
            String rawName) {
        requireOwner(actor);
        requireBusinessUnit(businessUnitId);

        String normalizedName = normalizeName(rawName, "Nama kategori wajib diisi (1-100 karakter).");

        if (masterRepository.existsCategoryByUnitAndNameIgnoreCase(businessUnitId, normalizedName, null)) {
            throw new DuplicateCategoryException(normalizedName);
        }

        Instant now = clock.instant();
        Category created;
        try {
            created = masterRepository.createCategory(businessUnitId, normalizedName, actor.userId(), now);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateCategoryException(normalizedName);
        }

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                created.businessUnitId(),
                "CATEGORY_CREATED",
                "category",
                String.valueOf(created.id()),
                null,
                categoryStateJson(created),
                null));

        return toCategorySummary(created);
    }

    @Transactional
    public CategorySummary updateCategory(
            AuthenticatedSession actor,
            long categoryId,
            String rawName,
            Boolean active) {
        requireOwner(actor);

        if (rawName == null && active == null) {
            throw new InvalidMasterInputException(
                    "Minimal satu perubahan (nama atau status aktif) harus diisi.",
                    Map.of("name", "Isi nama kategori atau status aktif yang ingin diperbarui."));
        }

        Category existing = masterRepository.findCategoryById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));

        String nextName = rawName != null
                ? normalizeName(rawName, "Nama kategori wajib diisi (1-100 karakter).")
                : existing.name();
        boolean nextActive = active != null ? active : existing.active();

        if (masterRepository.existsCategoryByUnitAndNameIgnoreCase(
                existing.businessUnitId(), nextName, existing.id())) {
            throw new DuplicateCategoryException(nextName);
        }

        Instant now = clock.instant();
        Category updated;
        try {
            updated = masterRepository.updateCategory(categoryId, nextName, nextActive, actor.userId(), now);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateCategoryException(nextName);
        }

        String action = existing.active() && !updated.active()
                ? "CATEGORY_DEACTIVATED"
                : (!existing.active() && updated.active() ? "CATEGORY_REACTIVATED" : "CATEGORY_UPDATED");

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                updated.businessUnitId(),
                action,
                "category",
                String.valueOf(updated.id()),
                categoryStateJson(existing),
                categoryStateJson(updated),
                null));

        return toCategorySummary(updated);
    }

    private static void requireOwner(AuthenticatedSession actor) {
        if (actor == null || !actor.isOwner()) {
            throw new MasterForbiddenException();
        }
    }

    private static String normalizeName(String rawName, String errorMessage) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.isEmpty() || trimmed.length() > 100) {
            throw new InvalidMasterInputException(errorMessage, Map.of("name", errorMessage));
        }
        return trimmed;
    }

    private static BusinessUnitSummary toUnitSummary(BusinessUnit unit) {
        return new BusinessUnitSummary(unit.id(), unit.code(), unit.name(), unit.active());
    }

    private static CategorySummary toCategorySummary(Category category) {
        return new CategorySummary(category.id(), category.businessUnitId(), category.name(), category.active());
    }

    private static String unitStateJson(BusinessUnit unit) {
        return "{\"code\":\"" + escapeJson(unit.code())
                + "\",\"name\":\"" + escapeJson(unit.name())
                + "\",\"is_active\":" + unit.active() + "}";
    }

    private static String categoryStateJson(Category category) {
        return "{\"business_unit_id\":\"" + category.businessUnitId()
                + "\",\"name\":\"" + escapeJson(category.name())
                + "\",\"is_active\":" + category.active() + "}";
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
