package com.tokorumahan.api.purchasing.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.inventory.InventoryApi;
import com.tokorumahan.api.inventory.InventoryBatchSummary;
import com.tokorumahan.api.inventory.ReceiveStockCommand;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.ProductApi;
import com.tokorumahan.api.products.ProductSummary;
import com.tokorumahan.api.products.ProductUnitDefinition;
import com.tokorumahan.api.purchasing.PurchasingApi;
import com.tokorumahan.api.purchasing.StockPurchasePaidEvent;
import com.tokorumahan.api.purchasing.domain.CreatePurchaseResult;
import com.tokorumahan.api.purchasing.domain.InvalidPurchaseInputException;
import com.tokorumahan.api.purchasing.domain.PurchaseNotFoundException;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi pencatatan kulakan (PUR): validasi produk & satuan melalui PRD,
 * penerimaan batch atomik melalui INV, idempotensi client_uuid, dan event pembayaran untuk FIN
 * (CON-01..03, CON-05..08, CON-10, CON-12).
 */
@Service
public class PurchasingService implements PurchasingApi {

    private final PurchaseRepository repository;
    private final MasterApi masterApi;
    private final ProductApi productApi;
    private final InventoryApi inventoryApi;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public PurchasingService(
            PurchaseRepository repository,
            MasterApi masterApi,
            ProductApi productApi,
            InventoryApi inventoryApi,
            AuditApi auditApi,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.repository = repository;
        this.masterApi = masterApi;
        this.productApi = productApi;
        this.inventoryApi = inventoryApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public long sumTotalPurchaseCost(UUID businessUnitId, LocalDate from, LocalDate to) {
        return repository.sumTotalCost(businessUnitId, from, to);
    }

    public record PurchaseItemInput(
            long productId,
            String unitName,
            BigDecimal quantityPurchased,
            Long lineCost,
            Long sellingPrice) {}

    @Transactional
    public CreatePurchaseResult createStockPurchase(
            AuthenticatedSession actor,
            UUID businessUnitId,
            UUID clientUuid,
            LocalDate purchaseDate,
            Boolean rawPaidFromCash,
            String rawNote,
            List<PurchaseItemInput> rawItems) {
        requireOwner(actor);

        if (clientUuid != null) {
            Optional<StockPurchase> existing = repository.findByClientUuid(clientUuid);
            if (existing.isPresent()) {
                return new CreatePurchaseResult(existing.get(), true);
            }
        }

        if (businessUnitId == null) {
            throw new InvalidPurchaseInputException(
                    "Unit usaha wajib dipilih.", Map.of("business_unit_id", "Unit usaha wajib diisi."));
        }
        masterApi.requireBusinessUnit(businessUnitId);

        Map<String, String> errors = new LinkedHashMap<>();
        if (purchaseDate == null) {
            errors.put("purchase_date", "Tanggal kulakan wajib diisi.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan kulakan maksimal 500 karakter.");
        }
        if (rawItems == null || rawItems.isEmpty()) {
            errors.put("items", "Minimal satu item kulakan harus diisi.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidPurchaseInputException("Data kulakan tidak valid. Periksa kembali masukan Anda.", errors);
        }

        List<PreparedItem> preparedItems = new ArrayList<>();
        long totalCost = 0L;

        for (int i = 0; i < rawItems.size(); i++) {
            PurchaseItemInput item = rawItems.get(i);
            ProductSummary product = productApi.requireProductInBusinessUnit(businessUnitId, item.productId());

            if (item.quantityPurchased() == null || item.quantityPurchased().compareTo(BigDecimal.ZERO) <= 0) {
                errors.put("items[" + i + "].quantity_purchased", "Kuantitas pembelian harus lebih besar dari 0.");
                continue;
            }
            if (item.lineCost() == null || item.lineCost() < 0L) {
                errors.put("items[" + i + "].line_cost", "Biaya pembelian tidak boleh negatif.");
                continue;
            }
            if (item.sellingPrice() == null || item.sellingPrice() < 0L) {
                errors.put("items[" + i + "].selling_price", "Harga jual batch tidak boleh negatif.");
                continue;
            }

            String requestedUnit = normalizeOptional(item.unitName());
            String effectiveUnitName = requestedUnit == null ? product.baseUnit() : requestedUnit;
            BigDecimal factor = resolveFactor(product, effectiveUnitName);
            if (factor == null || factor.compareTo(BigDecimal.ZERO) <= 0) {
                errors.put(
                        "items[" + i + "].unit_name",
                        "Satuan \"" + effectiveUnitName + "\" tidak terdaftar pada produk \"" + product.name() + "\".");
                continue;
            }

            BigDecimal qtyPurchased = item.quantityPurchased().setScale(3, RoundingMode.HALF_UP);
            BigDecimal qtyBase;
            try {
                qtyBase = productApi.convertToBaseUnit(product.id(), effectiveUnitName, qtyPurchased)
                        .setScale(3, RoundingMode.HALF_UP);
            } catch (RuntimeException ex) {
                errors.put("items[" + i + "].unit_name", ex.getMessage());
                continue;
            }

            BigDecimal unitCost = BigDecimal.valueOf(item.lineCost())
                    .divide(qtyBase, 2, RoundingMode.HALF_UP);
            totalCost = Math.addExact(totalCost, item.lineCost());

            preparedItems.add(new PreparedItem(
                    product,
                    qtyPurchased,
                    effectiveUnitName,
                    factor.setScale(3, RoundingMode.HALF_UP),
                    qtyBase,
                    item.lineCost(),
                    unitCost,
                    item.sellingPrice()));
        }

        if (!errors.isEmpty()) {
            throw new InvalidPurchaseInputException("Data rincian kulakan tidak valid.", errors);
        }

        Instant now = clock.instant();
        boolean paidFromCash = Boolean.TRUE.equals(rawPaidFromCash);
        String paymentStatus = paidFromCash ? "paid" : "unpaid";

        StockPurchase header = repository.createHeader(
                businessUnitId,
                clientUuid,
                purchaseDate,
                totalCost,
                paidFromCash,
                paymentStatus,
                note,
                actor.userId(),
                now);

        List<StockPurchaseItem> itemsToSave = new ArrayList<>();
        for (PreparedItem prep : preparedItems) {
            InventoryBatchSummary batch = inventoryApi.receiveStock(new ReceiveStockCommand(
                    businessUnitId,
                    prep.product().id(),
                    prep.quantityBase(),
                    prep.unitCost(),
                    prep.sellingPrice(),
                    "purchase",
                    header.id(),
                    now,
                    actor.userId(),
                    note != null ? note : "Kulakan #" + header.id()));

            itemsToSave.add(new StockPurchaseItem(
                    null,
                    header.id(),
                    businessUnitId,
                    prep.product().id(),
                    prep.product().name(),
                    prep.quantityPurchased(),
                    prep.unitName(),
                    prep.factorToBase(),
                    prep.quantityBase(),
                    prep.lineCost(),
                    prep.unitCost(),
                    prep.sellingPrice(),
                    batch.id(),
                    purchaseDate));
        }

        List<StockPurchaseItem> savedItems = repository.saveItems(header.id(), itemsToSave, now);
        StockPurchase fullPurchase = new StockPurchase(
                header.id(),
                header.businessUnitId(),
                header.clientUuid(),
                header.purchaseDate(),
                header.totalCost(),
                header.paidFromCash(),
                header.paymentStatus(),
                header.note(),
                savedItems,
                header.createdBy());

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                "STOCK_PURCHASE_CREATED",
                "stock_purchase",
                String.valueOf(header.id()),
                null,
                "{\"purchase_date\":\"" + purchaseDate
                        + "\",\"total_cost\":" + totalCost
                        + ",\"paid_from_cash\":" + paidFromCash
                        + ",\"item_count\":" + savedItems.size() + "}",
                note));

        // AC-PUR-004 & Decision Log #9: kas hanya berkurang bila pembayaran benar-benar dilakukan
        if (paidFromCash && totalCost > 0L) {
            eventPublisher.publishEvent(new StockPurchasePaidEvent(
                    header.id(),
                    businessUnitId,
                    totalCost,
                    purchaseDate,
                    actor.userId(),
                    now,
                    note));
        }

        return new CreatePurchaseResult(fullPurchase, false);
    }

    @Transactional(readOnly = true)
    public PurchasePage<StockPurchase> listStockPurchases(
            AuthenticatedSession actor,
            UUID businessUnitId,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage) {
        requireOwner(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        return repository.findPurchases(businessUnitId, from, to, safePage, safePerPage);
    }

    @Transactional(readOnly = true)
    public StockPurchase getStockPurchaseById(AuthenticatedSession actor, long purchaseId) {
        requireOwner(actor);
        return repository.findById(purchaseId)
                .orElseThrow(() -> new PurchaseNotFoundException(purchaseId));
    }

    @Transactional(readOnly = true)
    public PurchasePage<StockPurchaseItem> listProductPurchaseHistory(
            AuthenticatedSession actor,
            long productId,
            int page,
            int perPage) {
        requireOwner(actor);
        productApi.requireProduct(productId);
        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        return repository.findProductPurchaseHistory(productId, safePage, safePerPage);
    }

    private static BigDecimal resolveFactor(ProductSummary product, String unitName) {
        if (product.baseUnit().equalsIgnoreCase(unitName)) {
            return BigDecimal.ONE;
        }
        for (ProductUnitDefinition u : product.units()) {
            if (u.unitName().equalsIgnoreCase(unitName)) {
                return u.factorToBase();
            }
        }
        return null;
    }

    private static void requireOwner(AuthenticatedSession actor) {
        if (actor == null || !actor.isOwner()) {
            throw new PurchasingForbiddenException();
        }
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record PreparedItem(
            ProductSummary product,
            BigDecimal quantityPurchased,
            String unitName,
            BigDecimal factorToBase,
            BigDecimal quantityBase,
            long lineCost,
            BigDecimal unitCost,
            long sellingPrice) {}
}
