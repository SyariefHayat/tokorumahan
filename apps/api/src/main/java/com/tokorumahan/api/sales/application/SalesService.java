package com.tokorumahan.api.sales.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.inventory.AllocateStockCommand;
import com.tokorumahan.api.inventory.BatchAllocation;
import com.tokorumahan.api.inventory.InventoryApi;
import com.tokorumahan.api.inventory.ReverseSaleAllocationCommand;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.ProductApi;
import com.tokorumahan.api.products.ProductSummary;
import com.tokorumahan.api.sales.DailySalesSummary;
import com.tokorumahan.api.sales.SaleCancelledEvent;
import com.tokorumahan.api.sales.SaleCompletedEvent;
import com.tokorumahan.api.sales.SaleCorrectedEvent;
import com.tokorumahan.api.sales.SaleSnapshot;
import com.tokorumahan.api.sales.SalesApi;
import com.tokorumahan.api.sales.domain.CreateSaleResult;
import com.tokorumahan.api.sales.domain.InvalidSaleInputException;
import com.tokorumahan.api.sales.domain.Sale;
import com.tokorumahan.api.sales.domain.SaleConflictException;
import com.tokorumahan.api.sales.domain.SaleItem;
import com.tokorumahan.api.sales.domain.SaleItemAllocation;
import com.tokorumahan.api.sales.domain.SaleNotFoundException;
import com.tokorumahan.api.sales.domain.SalePage;
import com.tokorumahan.api.sales.domain.SalePayment;
import com.tokorumahan.api.sales.domain.SaleRepository;
import com.tokorumahan.api.sales.domain.SaleSearchFilter;
import com.tokorumahan.api.sales.domain.SaleSummaryView;
import com.tokorumahan.api.sales.domain.SalesForbiddenException;
import com.tokorumahan.api.users.UserApi;
import com.tokorumahan.api.users.UserAuthRecord;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi transaksi penjualan (SAL): validasi produk & unit, alokasi batch aktual via INV,
 * perhitungan harga/kembalian/bon di server, idempotensi client_uuid, pembatalan khusus Pemilik,
 * koreksi beralasan dengan jejak sebelum/sesudah, dan penerbitan event untuk CRD & FIN
 * (CON-01..06, CON-08..10, CON-12..13, REQ-F-SAL-001..020).
 */
@Service
public class SalesService implements SalesApi {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter SALE_DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;

    private final SaleRepository repository;
    private final MasterApi masterApi;
    private final ProductApi productApi;
    private final InventoryApi inventoryApi;
    private final UserApi userApi;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public SalesService(
            SaleRepository repository,
            MasterApi masterApi,
            ProductApi productApi,
            InventoryApi inventoryApi,
            UserApi userApi,
            AuditApi auditApi,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.repository = repository;
        this.masterApi = masterApi;
        this.productApi = productApi;
        this.inventoryApi = inventoryApi;
        this.userApi = userApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public record CartItemInput(long productId, BigDecimal quantity, Long preferredBatchId) {}

    public record PaymentInput(Long cashAmount, Long cashReceived, Long customerId, String customerName) {}

    @Override
    @Transactional(readOnly = true)
    public Optional<SaleSnapshot> findSaleSnapshotById(long saleId) {
        return repository.findById(saleId).map(SalesService::toSnapshot);
    }

    @Override
    @Transactional
    public void attachReceivableId(long saleId, long receivableId) {
        repository.attachReceivableId(saleId, receivableId, clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public DailySalesSummary summarizeDailySales(UUID businessUnitId, LocalDate operationDate) {
        if (businessUnitId == null || operationDate == null) {
            return DailySalesSummary.empty();
        }
        masterApi.requireBusinessUnit(businessUnitId);
        Instant fromInclusive = operationDate.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant toExclusive = operationDate.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        return repository.summarizeDailyCompletedSales(businessUnitId, fromInclusive, toExclusive);
    }

    @Transactional
    public CreateSaleResult createSale(
            AuthenticatedSession actor,
            UUID clientUuid,
            UUID businessUnitId,
            String rawDeviceId,
            String rawNote,
            List<CartItemInput> rawItems,
            PaymentInput rawPayment) {
        requireAuthenticated(actor);

        Map<String, String> basicErrors = new LinkedHashMap<>();
        if (clientUuid == null) {
            basicErrors.put("client_uuid", "client_uuid wajib diisi untuk idempotensi transaksi.");
        }
        if (businessUnitId == null) {
            basicErrors.put("business_unit_id", "Unit usaha wajib dipilih sebelum menyimpan penjualan.");
        }
        if (rawItems == null || rawItems.isEmpty()) {
            basicErrors.put("items", "Minimal satu item produk harus dimasukkan ke keranjang.");
        }
        if (rawPayment == null || rawPayment.cashAmount() == null) {
            basicErrors.put("payment.cash_amount", "Nominal pembayaran tunai wajib diisi (0 untuk bon penuh).");
        }
        String deviceId = normalizeOptional(rawDeviceId);
        if (deviceId != null && deviceId.length() > 120) {
            basicErrors.put("device_id", "Identitas perangkat maksimal 120 karakter.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            basicErrors.put("note", "Catatan penjualan maksimal 500 karakter.");
        }
        String customerName = rawPayment == null ? null : normalizeOptional(rawPayment.customerName());
        if (customerName != null && customerName.length() > 120) {
            basicErrors.put("payment.customer_name", "Nama pelanggan maksimal 120 karakter.");
        }
        if (!basicErrors.isEmpty()) {
            throw new InvalidSaleInputException(
                    "Data transaksi penjualan tidak valid. Periksa kembali masukan Anda.", basicErrors);
        }

        String requestHash = computeRequestHash(businessUnitId, rawItems, rawPayment, note);

        Optional<Sale> existing = repository.findByClientUuid(clientUuid);
        if (existing.isPresent()) {
            Sale found = existing.get();
            if (found.requestHash().equals(requestHash)) {
                return new CreateSaleResult(found, true);
            }
            throw new SaleConflictException(
                    "IDEMPOTENCY_CONFLICT",
                    "client_uuid sudah dipakai untuk transaksi lain dengan isi berbeda.");
        }

        masterApi.requireBusinessUnit(businessUnitId);

        List<ValidatedCartItem> validatedItems = validateCartItems(businessUnitId, rawItems);
        Instant now = clock.instant();
        String saleNumberPrefix = "SAL-" + now.atZone(BUSINESS_ZONE).toLocalDate().format(SALE_DATE_FMT);
        String cashierName = resolveCashierName(actor);

        Sale header = repository.createHeader(
                saleNumberPrefix,
                clientUuid,
                requestHash,
                businessUnitId,
                actor.userId(),
                cashierName,
                rawPayment.customerId(),
                customerName,
                now,
                deviceId,
                note,
                now);

        AllocationResult allocationResult = allocateItems(
                businessUnitId, header.id(), validatedItems, now, actor.userId(), "Penjualan " + header.saleNumber());

        SalePayment payment = computeAndValidatePayment(allocationResult.totalAmount(), rawPayment);
        Long finalCustomerId = payment.customerId();
        String finalCustomerName = finalCustomerId == null ? null : customerName;

        Sale finalized = repository.finalizeCreation(
                header.id(),
                allocationResult.totalAmount(),
                allocationResult.stockReviewFlagged(),
                allocationResult.items(),
                payment,
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                "SALE_CREATED",
                "sale",
                String.valueOf(finalized.id()),
                null,
                buildStateSnapshotJson(finalized),
                note));

        eventPublisher.publishEvent(new SaleCompletedEvent(
                finalized.id(),
                finalized.saleNumber(),
                businessUnitId,
                finalCustomerId,
                finalCustomerName,
                finalized.totalAmount(),
                payment.cashAmount(),
                payment.bonAmount(),
                finalized.soldAt(),
                actor.userId(),
                note));

        Sale latest = payment.bonAmount() > 0L
                ? repository.findById(finalized.id()).orElse(finalized)
                : finalized;

        return new CreateSaleResult(latest, false);
    }

    @Transactional(readOnly = true)
    public SalePage<SaleSummaryView> listSales(
            AuthenticatedSession actor,
            UUID businessUnitId,
            LocalDate from,
            LocalDate to,
            String saleNumber,
            Long productId,
            Long customerId,
            Long requestedCashierId,
            String status,
            int page,
            int perPage) {
        requireAuthenticated(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        String normalizedStatus = normalizeOptional(status);
        if (normalizedStatus != null
                && !normalizedStatus.equals("completed")
                && !normalizedStatus.equals("cancelled")) {
            throw new InvalidSaleInputException(
                    "Status filter tidak valid.",
                    Map.of("status", "Status hanya boleh 'completed' atau 'cancelled'."));
        }

        // CON-10 & kontrak: Kasir hanya melihat transaksi miliknya sendiri; parameter cashier_id diabaikan.
        Long effectiveCashierId = actor.isOwner() ? requestedCashierId : actor.userId();

        Instant fromInstant = from == null ? null : from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant toExclusive = to == null ? null : to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));

        return repository.search(new SaleSearchFilter(
                businessUnitId,
                fromInstant,
                toExclusive,
                normalizeOptional(saleNumber),
                productId,
                customerId,
                effectiveCashierId,
                normalizedStatus,
                safePage,
                safePerPage));
    }

    @Transactional(readOnly = true)
    public Sale getSaleById(AuthenticatedSession actor, long saleId) {
        requireAuthenticated(actor);
        Sale sale = repository.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
        if (!actor.isOwner() && sale.cashierId() != actor.userId()) {
            throw new SalesForbiddenException("Kasir hanya dapat melihat transaksi miliknya sendiri.");
        }
        return sale;
    }

    @Transactional
    public Sale cancelSale(AuthenticatedSession actor, long saleId, String rawReason) {
        requireAuthenticated(actor);
        // AC-SAL-016 & Decision Log D-00: pembatalan transaksi hanya untuk Pemilik
        if (!actor.isOwner()) {
            throw new SalesForbiddenException("Pembatalan transaksi penjualan hanya diizinkan untuk Pemilik.");
        }
        String reason = normalizeOptional(rawReason);
        if (reason == null || reason.length() > 500) {
            throw new InvalidSaleInputException(
                    "Alasan pembatalan wajib diisi.",
                    Map.of("reason", "Alasan pembatalan wajib diisi (maksimal 500 karakter)."));
        }

        Sale existing = repository.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
        if ("cancelled".equals(existing.status())) {
            throw new SaleConflictException(
                    "CANNOT_CANCEL", "Transaksi penjualan #" + existing.saleNumber() + " sudah dibatalkan.");
        }

        String beforeState = buildStateSnapshotJson(existing);
        Instant now = clock.instant();

        reverseAllItemAllocations(existing, now, actor.userId(), "Pembatalan " + existing.saleNumber() + ": " + reason);

        Sale cancelled = repository.recordCancellation(existing.id(), reason, actor.userId(), now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                existing.businessUnitId(),
                "SALE_CANCELLED",
                "sale",
                String.valueOf(existing.id()),
                beforeState,
                buildStateSnapshotJson(cancelled),
                reason));

        eventPublisher.publishEvent(new SaleCancelledEvent(
                cancelled.id(),
                cancelled.saleNumber(),
                cancelled.businessUnitId(),
                cancelled.customerId(),
                cancelled.payment().cashAmount(),
                cancelled.payment().bonAmount(),
                now,
                actor.userId(),
                reason));

        return cancelled;
    }

    @Transactional
    public Sale correctSale(
            AuthenticatedSession actor,
            long saleId,
            String rawReason,
            List<CartItemInput> rawItems,
            PaymentInput rawPayment) {
        requireAuthenticated(actor);

        Map<String, String> basicErrors = new LinkedHashMap<>();
        String reason = normalizeOptional(rawReason);
        if (reason == null || reason.length() > 500) {
            basicErrors.put("reason", "Alasan koreksi wajib diisi (maksimal 500 karakter).");
        }
        if (rawItems == null || rawItems.isEmpty()) {
            basicErrors.put("items", "Minimal satu item produk harus diisi pada koreksi transaksi.");
        }
        if (rawPayment == null || rawPayment.cashAmount() == null) {
            basicErrors.put("payment.cash_amount", "Nominal pembayaran tunai wajib diisi.");
        }
        String newCustomerName = rawPayment == null ? null : normalizeOptional(rawPayment.customerName());
        if (newCustomerName != null && newCustomerName.length() > 120) {
            basicErrors.put("payment.customer_name", "Nama pelanggan maksimal 120 karakter.");
        }
        if (!basicErrors.isEmpty()) {
            throw new InvalidSaleInputException(
                    "Data koreksi transaksi tidak valid. Periksa kembali masukan Anda.", basicErrors);
        }

        Sale existing = repository.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
        if ("cancelled".equals(existing.status())) {
            throw new SaleConflictException(
                    "CANNOT_CORRECT", "Transaksi yang sudah dibatalkan tidak dapat dikoreksi.");
        }

        Instant now = clock.instant();
        // Decision Log D-00 & #12: Kasir boleh mengoreksi transaksinya sendiri pada hari operasional WIB yang sama.
        if (!actor.isOwner()) {
            if (existing.cashierId() != actor.userId()) {
                throw new SalesForbiddenException("Kasir hanya dapat mengoreksi transaksi miliknya sendiri.");
            }
            LocalDate saleDateWib = existing.soldAt().atZone(BUSINESS_ZONE).toLocalDate();
            LocalDate todayWib = now.atZone(BUSINESS_ZONE).toLocalDate();
            if (!saleDateWib.equals(todayWib)) {
                throw new SalesForbiddenException(
                        "Koreksi transaksi hari sebelumnya hanya diizinkan untuk Pemilik.");
            }
        }

        List<ValidatedCartItem> validatedItems = validateCartItems(existing.businessUnitId(), rawItems);
        String beforeState = buildStateSnapshotJson(existing);

        // Balikkan dampak stok lama terlebih dahulu lalu alokasikan item baru dalam satu transaksi atomik.
        reverseAllItemAllocations(
                existing, now, actor.userId(), "Koreksi (pembalikan) " + existing.saleNumber() + ": " + reason);

        AllocationResult newAllocation = allocateItems(
                existing.businessUnitId(),
                existing.id(),
                validatedItems,
                now,
                actor.userId(),
                "Koreksi " + existing.saleNumber() + ": " + reason);

        SalePayment newPayment = computeAndValidatePayment(newAllocation.totalAmount(), rawPayment);
        Long finalCustomerId = newPayment.customerId();
        String finalCustomerName = finalCustomerId == null
                ? null
                : (newCustomerName != null ? newCustomerName : existing.customerName());

        int newRevision = existing.currentRevision() + 1;
        Sale previewAfter = new Sale(
                existing.id(),
                existing.saleNumber(),
                existing.clientUuid(),
                existing.requestHash(),
                existing.businessUnitId(),
                existing.cashierId(),
                existing.cashierName(),
                finalCustomerId,
                finalCustomerName,
                existing.soldAt(),
                existing.deviceId(),
                newAllocation.totalAmount(),
                existing.status(),
                newRevision,
                existing.receivableId(),
                newAllocation.stockReviewFlagged(),
                existing.note(),
                newAllocation.items(),
                newPayment,
                null,
                null,
                null,
                existing.corrections());
        String afterState = buildStateSnapshotJson(previewAfter);

        Sale corrected = repository.recordCorrection(
                existing.id(),
                newRevision,
                newAllocation.totalAmount(),
                finalCustomerId,
                finalCustomerName,
                newAllocation.stockReviewFlagged(),
                newAllocation.items(),
                newPayment,
                reason,
                beforeState,
                afterState,
                actor.userId(),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                existing.businessUnitId(),
                "SALE_CORRECTED",
                "sale",
                String.valueOf(existing.id()),
                beforeState,
                afterState,
                reason));

        eventPublisher.publishEvent(new SaleCorrectedEvent(
                corrected.id(),
                corrected.saleNumber(),
                corrected.businessUnitId(),
                existing.customerId(),
                finalCustomerId,
                finalCustomerName,
                existing.totalAmount(),
                corrected.totalAmount(),
                existing.payment().cashAmount(),
                newPayment.cashAmount(),
                existing.payment().bonAmount(),
                newPayment.bonAmount(),
                now,
                actor.userId(),
                reason));

        return corrected;
    }

    private List<ValidatedCartItem> validateCartItems(UUID businessUnitId, List<CartItemInput> rawItems) {
        Map<String, String> errors = new LinkedHashMap<>();
        List<ValidatedCartItem> validated = new ArrayList<>();

        for (int i = 0; i < rawItems.size(); i++) {
            CartItemInput item = rawItems.get(i);
            if (item == null || item.productId() <= 0) {
                errors.put("items[" + i + "].product_id", "Produk wajib dipilih.");
                continue;
            }
            if (item.quantity() == null || item.quantity().compareTo(BigDecimal.ZERO) <= 0) {
                errors.put("items[" + i + "].quantity", "Kuantitas produk harus lebih besar dari 0.");
                continue;
            }
            ProductSummary product = productApi.requireProductInBusinessUnit(businessUnitId, item.productId());
            if (!product.active()) {
                errors.put(
                        "items[" + i + "].product_id",
                        "Produk \"" + product.name() + "\" sedang nonaktif dan tidak dapat dijual.");
                continue;
            }
            BigDecimal scaledQty = item.quantity().setScale(3, RoundingMode.HALF_UP);
            validated.add(new ValidatedCartItem(product, scaledQty, item.preferredBatchId()));
        }

        if (!errors.isEmpty()) {
            throw new InvalidSaleInputException("Data item penjualan tidak valid.", errors);
        }
        return validated;
    }

    private AllocationResult allocateItems(
            UUID businessUnitId,
            long saleId,
            List<ValidatedCartItem> validatedItems,
            Instant occurredAt,
            long actorUserId,
            String note) {
        List<SaleItem> builtItems = new ArrayList<>();
        long grandTotal = 0L;
        boolean anyDeficit = false;

        for (ValidatedCartItem item : validatedItems) {
            List<BatchAllocation> batchAllocs = inventoryApi.allocateStock(new AllocateStockCommand(
                    businessUnitId,
                    item.product().id(),
                    item.preferredBatchId(),
                    item.quantity(),
                    "sale",
                    "sale",
                    saleId,
                    false,
                    occurredAt,
                    actorUserId,
                    note));

            List<SaleItemAllocation> domainAllocs = new ArrayList<>();
            long itemSubtotal = 0L;
            for (BatchAllocation ba : batchAllocs) {
                long lineTotal = ba.quantity()
                        .multiply(BigDecimal.valueOf(ba.sellingPrice()))
                        .setScale(0, RoundingMode.HALF_UP)
                        .longValueExact();
                itemSubtotal = Math.addExact(itemSubtotal, lineTotal);
                if (ba.deficit()) {
                    anyDeficit = true;
                }
                domainAllocs.add(new SaleItemAllocation(
                        null,
                        ba.batchId(),
                        ba.quantity().setScale(3, RoundingMode.HALF_UP),
                        ba.sellingPrice(),
                        lineTotal,
                        ba.unitCost().setScale(2, RoundingMode.HALF_UP),
                        ba.deficit()));
            }
            grandTotal = Math.addExact(grandTotal, itemSubtotal);
            builtItems.add(new SaleItem(
                    null,
                    item.product().id(),
                    item.product().name(),
                    item.quantity(),
                    itemSubtotal,
                    domainAllocs));
        }

        return new AllocationResult(builtItems, grandTotal, anyDeficit);
    }

    private void reverseAllItemAllocations(Sale sale, Instant occurredAt, long actorUserId, String note) {
        for (SaleItem item : sale.items()) {
            List<ReverseSaleAllocationCommand.BatchQuantity> batchQuantities = item.allocations().stream()
                    .map(a -> new ReverseSaleAllocationCommand.BatchQuantity(a.batchId(), a.quantity()))
                    .toList();
            if (!batchQuantities.isEmpty()) {
                inventoryApi.reverseSaleAllocation(new ReverseSaleAllocationCommand(
                        sale.businessUnitId(),
                        item.productId(),
                        sale.id(),
                        batchQuantities,
                        occurredAt,
                        actorUserId,
                        note));
            }
        }
    }

    private static SalePayment computeAndValidatePayment(long totalAmount, PaymentInput input) {
        Map<String, String> errors = new LinkedHashMap<>();
        long cashAmount = input.cashAmount() == null ? -1L : input.cashAmount();
        if (cashAmount < 0L) {
            errors.put("payment.cash_amount", "Nominal pembayaran tunai tidak boleh negatif.");
        } else if (cashAmount > totalAmount) {
            errors.put(
                    "payment.cash_amount",
                    "Bagian pembayaran tunai (Rp" + cashAmount + ") tidak boleh melebihi total belanja (Rp"
                            + totalAmount + ").");
        }

        long bonAmount = Math.max(0L, totalAmount - Math.max(0L, cashAmount));
        Long customerId = input.customerId();
        if (bonAmount > 0L && (customerId == null || customerId <= 0L)) {
            errors.put("payment.customer_id", "Pelanggan wajib dipilih untuk transaksi dengan pembayaran bon.");
        }

        long cashReceived;
        if (cashAmount > 0L) {
            if (input.cashReceived() == null || input.cashReceived() < cashAmount) {
                errors.put(
                        "payment.cash_received",
                        "Uang tunai yang diterima kurang dari bagian tunai yang harus dibayar.");
                cashReceived = 0L;
            } else {
                cashReceived = input.cashReceived();
            }
        } else {
            long provided = input.cashReceived() == null ? 0L : input.cashReceived();
            if (provided < 0L) {
                errors.put("payment.cash_received", "Uang tunai diterima tidak boleh negatif.");
            } else if (provided > 0L) {
                errors.put(
                        "payment.cash_received",
                        "Transaksi bon penuh tidak boleh memiliki uang tunai diterima lebih dari 0.");
            }
            cashReceived = 0L;
        }

        if (!errors.isEmpty()) {
            throw new InvalidSaleInputException(
                    errors.values().iterator().next(), errors);
        }

        long changeAmount = cashReceived - cashAmount;
        return new SalePayment(cashAmount, cashReceived, changeAmount, bonAmount, bonAmount > 0L ? customerId : customerId);
    }

    private String resolveCashierName(AuthenticatedSession actor) {
        return userApi.findAuthRecordById(actor.userId())
                .map(UserAuthRecord::fullName)
                .filter(n -> n != null && !n.isBlank())
                .orElse(actor.username());
    }

    private static void requireAuthenticated(AuthenticatedSession actor) {
        if (actor == null) {
            throw new SalesForbiddenException("Sesi pengguna tidak valid.");
        }
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String computeRequestHash(
            UUID businessUnitId,
            List<CartItemInput> items,
            PaymentInput payment,
            String note) {
        StringBuilder sb = new StringBuilder();
        sb.append("u=").append(businessUnitId).append(';');
        sb.append("p=").append(payment.cashAmount())
                .append(':').append(payment.cashReceived())
                .append(':').append(payment.customerId())
                .append(':').append(normalizeOptional(payment.customerName())).append(';');
        sb.append("n=").append(note).append(';');
        for (CartItemInput item : items) {
            BigDecimal q = item.quantity() == null ? null : item.quantity().setScale(3, RoundingMode.HALF_UP);
            sb.append("i=").append(item.productId())
                    .append(':').append(q)
                    .append(':').append(item.preferredBatchId()).append(';');
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    private static String buildStateSnapshotJson(Sale sale) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"sale_number\":\"").append(escapeJson(sale.saleNumber())).append('"');
        sb.append(",\"status\":\"").append(escapeJson(sale.status())).append('"');
        sb.append(",\"total_amount\":").append(sale.totalAmount());
        sb.append(",\"cash_amount\":").append(sale.payment().cashAmount());
        sb.append(",\"cash_received\":").append(sale.payment().cashReceived());
        sb.append(",\"change_amount\":").append(sale.payment().changeAmount());
        sb.append(",\"bon_amount\":").append(sale.payment().bonAmount());
        sb.append(",\"customer_id\":").append(sale.customerId() == null ? "null" : sale.customerId());
        sb.append(",\"items\":[");
        for (int i = 0; i < sale.items().size(); i++) {
            SaleItem it = sale.items().get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"product_id\":").append(it.productId())
                    .append(",\"quantity\":").append(it.quantity().stripTrailingZeros().toPlainString())
                    .append(",\"subtotal\":").append(it.subtotal()).append('}');
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static SaleSnapshot toSnapshot(Sale s) {
        return new SaleSnapshot(
                s.id(),
                s.saleNumber(),
                s.businessUnitId(),
                s.cashierId(),
                s.cashierName(),
                s.customerId(),
                s.customerName(),
                s.soldAt(),
                s.totalAmount(),
                s.payment().cashAmount(),
                s.payment().bonAmount(),
                s.status(),
                s.receivableId());
    }

    private record ValidatedCartItem(ProductSummary product, BigDecimal quantity, Long preferredBatchId) {}

    private record AllocationResult(List<SaleItem> items, long totalAmount, boolean stockReviewFlagged) {}
}
