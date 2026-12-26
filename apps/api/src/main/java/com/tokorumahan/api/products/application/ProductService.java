package com.tokorumahan.api.products.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.ProductApi;
import com.tokorumahan.api.products.ProductSummary;
import com.tokorumahan.api.products.ProductUnitDefinition;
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
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi katalog produk per unit usaha, satuan konversi, riwayat harga append-only,
 * privasi harga modal untuk Kasir, dan audit (CON-01..05, CON-10, CON-12).
 */
@Service
public class ProductService implements ProductApi {

    private final ProductRepository productRepository;
    private final MasterApi masterApi;
    private final AuditApi auditApi;
    private final Clock clock;

    public ProductService(
            ProductRepository productRepository,
            MasterApi masterApi,
            AuditApi auditApi,
            Clock clock) {
        this.productRepository = productRepository;
        this.masterApi = masterApi;
        this.auditApi = auditApi;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductSummary requireProductInBusinessUnit(UUID businessUnitId, long productId) {
        masterApi.requireBusinessUnit(businessUnitId);
        Product product = productRepository.findById(productId)
                .filter(p -> p.businessUnitId().equals(businessUnitId))
                .orElseThrow(() -> new ProductNotFoundException(productId));
        return toSummary(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductSummary requireProduct(long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        return toSummary(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductSummary> listProductsByBusinessUnit(UUID businessUnitId) {
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        return productRepository.search(new ProductSearchFilter(
                        businessUnitId, null, null, null, null, 1, 1000))
                .items()
                .stream()
                .map(ProductService::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal convertToBaseUnit(long productId, String unitName, BigDecimal quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        return product.convertToBaseUnit(unitName, quantity);
    }

    @Transactional(readOnly = true)
    public PageResult<Product> searchProducts(
            AuthenticatedSession actor,
            UUID businessUnitId,
            String query,
            Long categoryId,
            String barcode,
            Boolean isActive,
            int page,
            int perPage) {
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        // AC-PRD-009: Kasir secara default hanya melihat produk aktif untuk transaksi baru
        Boolean effectiveActive = isActive;
        if (effectiveActive == null && (actor == null || !actor.isOwner())) {
            effectiveActive = Boolean.TRUE;
        }
        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        return productRepository.search(new ProductSearchFilter(
                businessUnitId,
                normalizeOptional(query),
                categoryId,
                normalizeOptional(barcode),
                effectiveActive,
                safePage,
                safePerPage));
    }

    @Transactional(readOnly = true)
    public Product getProduct(long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    @Transactional
    public Product createProduct(
            AuthenticatedSession actor,
            UUID businessUnitId,
            Long categoryId,
            String rawCode,
            String rawBarcode,
            String rawName,
            String rawBaseUnit,
            BigDecimal rawMinStock,
            Long rawCostPrice,
            Long rawSellingPrice,
            List<ProductUnitDefinition> rawUnits) {
        requireOwner(actor);
        masterApi.requireBusinessUnit(businessUnitId);
        if (categoryId != null) {
            masterApi.requireActiveCategoryInBusinessUnit(businessUnitId, categoryId);
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String name = normalizeRequired(rawName, 150, "name", "Nama produk wajib diisi (1-150 karakter).", errors);
        String baseUnit = normalizeRequired(rawBaseUnit, 50, "base_unit", "Satuan dasar wajib diisi (1-50 karakter).", errors);
        String code = normalizeOptionalBounded(rawCode, 50, "code", "Kode produk maksimal 50 karakter.", errors);
        String barcode = normalizeOptionalBounded(rawBarcode, 64, "barcode", "Barcode maksimal 64 karakter.", errors);

        BigDecimal minStock = rawMinStock == null ? BigDecimal.ZERO : rawMinStock;
        if (minStock.compareTo(BigDecimal.ZERO) < 0) {
            errors.put("min_stock", "Stok minimum tidak boleh negatif.");
        }

        long costPrice = rawCostPrice == null ? 0L : rawCostPrice;
        if (costPrice < 0L) {
            errors.put("cost_price", "Harga modal tidak boleh negatif.");
        }

        long sellingPrice = rawSellingPrice == null ? -1L : rawSellingPrice;
        if (sellingPrice < 0L) {
            errors.put("selling_price", "Harga jual wajib diisi dan tidak boleh negatif.");
        }

        List<ProductUnitDefinition> normalizedUnits = validateUnits(rawUnits, baseUnit, errors);

        if (!errors.isEmpty()) {
            throw new InvalidProductInputException("Data produk tidak valid. Periksa kembali masukan Anda.", errors);
        }

        ensureNoDuplicates(businessUnitId, name, code, barcode, null);

        Instant now = clock.instant();
        Product toCreate = new Product(
                null,
                businessUnitId,
                categoryId,
                code,
                barcode,
                name,
                baseUnit,
                minStock.setScale(3, RoundingMode.HALF_UP),
                costPrice,
                sellingPrice,
                true,
                normalizedUnits);

        Product created;
        try {
            created = productRepository.createProduct(toCreate, actor.userId(), now);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateProductException("Nama, kode, atau barcode produk sudah terdaftar pada unit usaha ini.");
        }

        productRepository.appendPriceHistory(new PriceHistoryEntry(
                null,
                created.id(),
                null,
                created.currentCostPrice(),
                null,
                created.currentSellingPrice(),
                actor.userId(),
                now));

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                created.businessUnitId(),
                "PRODUCT_CREATED",
                "product",
                String.valueOf(created.id()),
                null,
                productStateJson(created),
                null));

        return created;
    }

    @Transactional
    public Product updateProduct(
            AuthenticatedSession actor,
            long productId,
            boolean categoryIdProvided,
            Long newCategoryId,
            boolean codeProvided,
            String rawCode,
            boolean barcodeProvided,
            String rawBarcode,
            String rawName,
            BigDecimal rawMinStock,
            Long rawCostPrice,
            Long rawSellingPrice,
            Boolean rawIsActive) {
        requireOwner(actor);

        Product existing = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));

        if (!categoryIdProvided && !codeProvided && !barcodeProvided
                && rawName == null && rawMinStock == null
                && rawCostPrice == null && rawSellingPrice == null && rawIsActive == null) {
            throw new InvalidProductInputException(
                    "Minimal satu perubahan produk harus diisi.",
                    Map.of("name", "Isi perubahan produk yang ingin disimpan."));
        }

        Long targetCategoryId = existing.categoryId();
        if (categoryIdProvided) {
            if (newCategoryId != null && !Objects.equals(newCategoryId, existing.categoryId())) {
                masterApi.requireActiveCategoryInBusinessUnit(existing.businessUnitId(), newCategoryId);
            }
            targetCategoryId = newCategoryId;
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String targetName = rawName != null
                ? normalizeRequired(rawName, 150, "name", "Nama produk wajib diisi (1-150 karakter).", errors)
                : existing.name();
        String targetCode = codeProvided
                ? normalizeOptionalBounded(rawCode, 50, "code", "Kode produk maksimal 50 karakter.", errors)
                : existing.code();
        String targetBarcode = barcodeProvided
                ? normalizeOptionalBounded(rawBarcode, 64, "barcode", "Barcode maksimal 64 karakter.", errors)
                : existing.barcode();

        BigDecimal targetMinStock = existing.minStock();
        if (rawMinStock != null) {
            if (rawMinStock.compareTo(BigDecimal.ZERO) < 0) {
                errors.put("min_stock", "Stok minimum tidak boleh negatif.");
            } else {
                targetMinStock = rawMinStock.setScale(3, RoundingMode.HALF_UP);
            }
        }

        long targetCostPrice = rawCostPrice != null ? rawCostPrice : existing.currentCostPrice();
        if (targetCostPrice < 0L) {
            errors.put("current_cost_price", "Harga modal tidak boleh negatif.");
        }

        long targetSellingPrice = rawSellingPrice != null ? rawSellingPrice : existing.currentSellingPrice();
        if (targetSellingPrice < 0L) {
            errors.put("current_selling_price", "Harga jual tidak boleh negatif.");
        }

        if (!errors.isEmpty()) {
            throw new InvalidProductInputException("Data pembaruan produk tidak valid.", errors);
        }

        ensureNoDuplicates(existing.businessUnitId(), targetName, targetCode, targetBarcode, existing.id());

        boolean targetActive = rawIsActive != null ? rawIsActive : existing.active();
        Instant now = clock.instant();

        Product toSave = new Product(
                existing.id(),
                existing.businessUnitId(),
                targetCategoryId,
                targetCode,
                targetBarcode,
                targetName,
                existing.baseUnit(),
                targetMinStock,
                targetCostPrice,
                targetSellingPrice,
                targetActive,
                existing.units());

        Product updated;
        try {
            updated = productRepository.updateProduct(toSave, actor.userId(), now);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateProductException("Nama, kode, atau barcode produk sudah terdaftar pada unit usaha ini.");
        }

        boolean priceChanged = existing.currentCostPrice() != updated.currentCostPrice()
                || existing.currentSellingPrice() != updated.currentSellingPrice();

        if (priceChanged) {
            productRepository.appendPriceHistory(new PriceHistoryEntry(
                    null,
                    updated.id(),
                    existing.currentCostPrice(),
                    updated.currentCostPrice(),
                    existing.currentSellingPrice(),
                    updated.currentSellingPrice(),
                    actor.userId(),
                    now));
        }

        String action;
        if (priceChanged) {
            action = "PRODUCT_PRICE_UPDATED";
        } else if (existing.active() && !updated.active()) {
            action = "PRODUCT_DEACTIVATED";
        } else if (!existing.active() && updated.active()) {
            action = "PRODUCT_REACTIVATED";
        } else {
            action = "PRODUCT_UPDATED";
        }

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                updated.businessUnitId(),
                action,
                "product",
                String.valueOf(updated.id()),
                productStateJson(existing),
                productStateJson(updated),
                null));

        return updated;
    }

    @Transactional
    public List<ProductUnitDefinition> replaceProductUnits(
            AuthenticatedSession actor,
            long productId,
            List<ProductUnitDefinition> rawUnits) {
        requireOwner(actor);
        Product existing = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));

        Map<String, String> errors = new LinkedHashMap<>();
        List<ProductUnitDefinition> normalizedUnits = validateUnits(rawUnits, existing.baseUnit(), errors);
        if (!errors.isEmpty()) {
            throw new InvalidProductInputException("Data satuan konversi tidak valid.", errors);
        }

        Instant now = clock.instant();
        List<ProductUnitDefinition> saved = productRepository.replaceUnits(productId, normalizedUnits, now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                existing.businessUnitId(),
                "PRODUCT_UNITS_UPDATED",
                "product",
                String.valueOf(existing.id()),
                unitsStateJson(existing.units()),
                unitsStateJson(saved),
                null));

        return saved;
    }

    @Transactional(readOnly = true)
    public PageResult<PriceHistoryEntry> listPriceHistory(
            AuthenticatedSession actor,
            long productId,
            int page,
            int perPage) {
        requireOwner(actor);
        if (productRepository.findById(productId).isEmpty()) {
            throw new ProductNotFoundException(productId);
        }
        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        return productRepository.findPriceHistory(productId, safePage, safePerPage);
    }

    private void ensureNoDuplicates(
            UUID businessUnitId,
            String name,
            String code,
            String barcode,
            Long excludeProductId) {
        if (productRepository.existsDuplicateName(businessUnitId, name, excludeProductId)) {
            throw new DuplicateProductException("Nama produk \"" + name + "\" sudah terdaftar pada unit usaha ini.");
        }
        if (code != null && productRepository.existsDuplicateCode(businessUnitId, code, excludeProductId)) {
            throw new DuplicateProductException("Kode produk \"" + code + "\" sudah terdaftar pada unit usaha ini.");
        }
        if (barcode != null && productRepository.existsDuplicateBarcode(businessUnitId, barcode, excludeProductId)) {
            throw new DuplicateProductException("Barcode \"" + barcode + "\" sudah terdaftar pada unit usaha ini.");
        }
    }

    private static List<ProductUnitDefinition> validateUnits(
            List<ProductUnitDefinition> rawUnits,
            String baseUnit,
            Map<String, String> errors) {
        if (rawUnits == null || rawUnits.isEmpty()) {
            return List.of();
        }
        List<ProductUnitDefinition> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < rawUnits.size(); i++) {
            ProductUnitDefinition item = rawUnits.get(i);
            String unitName = item == null || item.unitName() == null ? "" : item.unitName().trim();
            BigDecimal factor = item == null ? null : item.factorToBase();
            if (unitName.isEmpty() || unitName.length() > 50) {
                errors.put("units[" + i + "].unit_name", "Nama satuan wajib diisi (1-50 karakter).");
                continue;
            }
            if (baseUnit != null && unitName.equalsIgnoreCase(baseUnit)) {
                errors.put("units[" + i + "].unit_name", "Satuan alternatif tidak boleh sama dengan satuan dasar.");
                continue;
            }
            String lower = unitName.toLowerCase(Locale.ROOT);
            if (!seen.add(lower)) {
                errors.put("units[" + i + "].unit_name", "Nama satuan alternatif duplikat: " + unitName);
                continue;
            }
            if (factor == null || factor.compareTo(BigDecimal.ZERO) <= 0) {
                errors.put("units[" + i + "].factor_to_base", "Faktor konversi harus lebih besar dari 0.");
                continue;
            }
            result.add(new ProductUnitDefinition(unitName, factor.setScale(3, RoundingMode.HALF_UP)));
        }
        return result;
    }

    private static void requireOwner(AuthenticatedSession actor) {
        if (actor == null || !actor.isOwner()) {
            throw new ProductForbiddenException();
        }
    }

    private static String normalizeRequired(
            String raw,
            int maxLen,
            String field,
            String message,
            Map<String, String> errors) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > maxLen) {
            errors.put(field, message);
            return trimmed;
        }
        return trimmed;
    }

    private static String normalizeOptionalBounded(
            String raw,
            int maxLen,
            String field,
            String message,
            Map<String, String> errors) {
        String normalized = normalizeOptional(raw);
        if (normalized != null && normalized.length() > maxLen) {
            errors.put(field, message);
        }
        return normalized;
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static ProductSummary toSummary(Product p) {
        return new ProductSummary(
                p.id(),
                p.businessUnitId(),
                p.categoryId(),
                p.code(),
                p.barcode(),
                p.name(),
                p.baseUnit(),
                p.minStock(),
                p.currentCostPrice(),
                p.currentSellingPrice(),
                p.active(),
                p.units());
    }

    private static String productStateJson(Product p) {
        return "{\"business_unit_id\":\"" + p.businessUnitId()
                + "\",\"category_id\":" + p.categoryId()
                + ",\"name\":\"" + escapeJson(p.name())
                + "\",\"cost_price\":" + p.currentCostPrice()
                + ",\"selling_price\":" + p.currentSellingPrice()
                + ",\"is_active\":" + p.active() + "}";
    }

    private static String unitsStateJson(List<ProductUnitDefinition> units) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < units.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            ProductUnitDefinition u = units.get(i);
            sb.append("{\"unit_name\":\"").append(escapeJson(u.unitName()))
                    .append("\",\"factor_to_base\":").append(u.factorToBase().toPlainString()).append('}');
        }
        return sb.append(']').toString();
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
