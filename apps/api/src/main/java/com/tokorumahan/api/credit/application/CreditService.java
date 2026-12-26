package com.tokorumahan.api.credit.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.credit.CreditApi;
import com.tokorumahan.api.credit.CreditConflictException;
import com.tokorumahan.api.credit.CustomerNotFoundException;
import com.tokorumahan.api.credit.ReceivablePaymentRecordedEvent;
import com.tokorumahan.api.credit.domain.CreatePaymentResult;
import com.tokorumahan.api.credit.domain.CreditForbiddenException;
import com.tokorumahan.api.credit.domain.CreditPage;
import com.tokorumahan.api.credit.domain.CreditRepository;
import com.tokorumahan.api.credit.domain.Customer;
import com.tokorumahan.api.credit.domain.CustomerReceivableSummaryView;
import com.tokorumahan.api.credit.domain.InvalidCreditInputException;
import com.tokorumahan.api.credit.domain.Receivable;
import com.tokorumahan.api.credit.domain.ReceivableNotFoundException;
import com.tokorumahan.api.credit.domain.ReceivablePayment;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.sales.SaleCancelledEvent;
import com.tokorumahan.api.sales.SaleCompletedEvent;
import com.tokorumahan.api.sales.SaleCorrectedEvent;
import com.tokorumahan.api.sales.SalesApi;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Layanan domain modul Credit (CRD): direktori pelanggan global, piutang per transaksi bon,
 * pembayaran piutang terpisah dari penjualan, alokasi Decision Log #1 (bon terpilih lalu bon
 * terbuka tertua termasuk lintas unit), idempotensi client_uuid, dan event kas per unit untuk FIN
 * (REQ-F-CRD-001..012, AC-CRD-001..013, CON-01..04, CON-06, CON-08, CON-10, CON-12).
 */
@Service
public class CreditService implements CreditApi {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Jakarta");
    private static final Set<String> VALID_RECEIVABLE_STATUSES = Set.of("open", "partial", "paid", "cancelled");

    private final CreditRepository repository;
    private final MasterApi masterApi;
    private final SalesApi salesApi;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public CreditService(
            CreditRepository repository,
            MasterApi masterApi,
            SalesApi salesApi,
            AuditApi auditApi,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.repository = repository;
        this.masterApi = masterApi;
        this.salesApi = salesApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public record ManualAllocationInput(long receivableId, long amount) {}

    @Override
    @Transactional(readOnly = true)
    public long sumOpenReceivables(UUID businessUnitId) {
        return repository.sumOpenReceivables(businessUnitId);
    }

    // -------------------------------------------------------------------------
    // Pelanggan (global lintas unit, CON-02)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public CreditPage<Customer> listCustomers(
            AuthenticatedSession actor, String query, Boolean active, int page, int perPage) {
        requireAuthenticated(actor);
        return repository.searchCustomers(
                normalizeOptional(query), active, Math.max(1, page), Math.min(100, Math.max(1, perPage)));
    }

    @Transactional(readOnly = true)
    public Customer getCustomerById(AuthenticatedSession actor, long customerId) {
        requireAuthenticated(actor);
        return repository.findCustomerById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
    }

    @Transactional
    public Customer createCustomer(
            AuthenticatedSession actor,
            String rawName,
            String rawPhone,
            String rawAddress,
            String rawNote) {
        requireAuthenticated(actor);

        Map<String, String> errors = new LinkedHashMap<>();
        String name = normalizeOptional(rawName);
        if (name == null || name.length() > 120) {
            errors.put("name", "Nama pelanggan wajib diisi (maksimal 120 karakter).");
        }
        String phone = normalizeOptional(rawPhone);
        if (phone != null && phone.length() > 40) {
            errors.put("phone", "Nomor telepon maksimal 40 karakter.");
        }
        String address = normalizeOptional(rawAddress);
        if (address != null && address.length() > 500) {
            errors.put("address", "Alamat maksimal 500 karakter.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan pelanggan maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidCreditInputException("Data pelanggan tidak valid.", errors);
        }

        Instant now = clock.instant();
        Customer created = repository.createCustomer(name, phone, address, note, actor.userId(), now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                null,
                "CUSTOMER_CREATED",
                "customer",
                String.valueOf(created.id()),
                null,
                "{\"name\":\"" + escapeJson(created.name()) + "\",\"is_active\":true}",
                null));

        return created;
    }

    @Transactional
    public Customer updateCustomer(
            AuthenticatedSession actor,
            long customerId,
            String rawName,
            String rawPhone,
            String rawAddress,
            String rawNote,
            Boolean active) {
        requireAuthenticated(actor);
        if (!actor.isOwner()) {
            throw new CreditForbiddenException("Perubahan data pelanggan hanya diizinkan untuk Pemilik.");
        }

        Customer existing = repository.findCustomerById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));

        Map<String, String> errors = new LinkedHashMap<>();
        String name = rawName == null ? existing.name() : normalizeOptional(rawName);
        if (name == null || name.length() > 120) {
            errors.put("name", "Nama pelanggan tidak boleh kosong (maksimal 120 karakter).");
        }
        String phone = rawPhone == null ? existing.phone() : normalizeOptional(rawPhone);
        if (phone != null && phone.length() > 40) {
            errors.put("phone", "Nomor telepon maksimal 40 karakter.");
        }
        String address = rawAddress == null ? existing.address() : normalizeOptional(rawAddress);
        if (address != null && address.length() > 500) {
            errors.put("address", "Alamat maksimal 500 karakter.");
        }
        String note = rawNote == null ? existing.note() : normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan pelanggan maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidCreditInputException("Data perubahan pelanggan tidak valid.", errors);
        }

        Instant now = clock.instant();
        Customer updated = repository.updateCustomer(
                customerId, name, phone, address, note, active, actor.userId(), now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                null,
                "CUSTOMER_UPDATED",
                "customer",
                String.valueOf(customerId),
                "{\"name\":\"" + escapeJson(existing.name()) + "\",\"is_active\":" + existing.active() + "}",
                "{\"name\":\"" + escapeJson(updated.name()) + "\",\"is_active\":" + updated.active() + "}",
                null));

        return updated;
    }

    // -------------------------------------------------------------------------
    // Piutang (terikat unit usaha asal, CON-02)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public CreditPage<Receivable> listReceivables(
            AuthenticatedSession actor,
            UUID businessUnitId,
            Long customerId,
            String status,
            int page,
            int perPage) {
        requireAuthenticated(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        String normalizedStatus = normalizeOptional(status);
        if (normalizedStatus != null && !VALID_RECEIVABLE_STATUSES.contains(normalizedStatus)) {
            throw new InvalidCreditInputException(
                    "Status piutang tidak valid.",
                    Map.of("status", "Status hanya boleh: open, partial, paid, atau cancelled."));
        }
        return repository.searchReceivables(
                businessUnitId,
                customerId,
                normalizedStatus,
                Math.max(1, page),
                Math.min(100, Math.max(1, perPage)));
    }

    @Transactional(readOnly = true)
    public CreditPage<CustomerReceivableSummaryView> listReceivableSummary(
            AuthenticatedSession actor, UUID businessUnitId, int page, int perPage) {
        requireAuthenticated(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        return repository.summarizeOpenReceivables(
                businessUnitId, Math.max(1, page), Math.min(100, Math.max(1, perPage)));
    }

    @Transactional(readOnly = true)
    public Receivable getReceivableById(AuthenticatedSession actor, long receivableId) {
        requireAuthenticated(actor);
        return repository.findReceivableById(receivableId)
                .orElseThrow(() -> new ReceivableNotFoundException(receivableId));
    }

    // -------------------------------------------------------------------------
    // Pembayaran Bon & Alokasi Decision Log #1 (CON-02, CON-03, CON-06, CON-08)
    // -------------------------------------------------------------------------

    @Transactional
    public CreatePaymentResult recordPayment(
            AuthenticatedSession actor,
            UUID clientUuid,
            UUID businessUnitId,
            Long customerId,
            Long rawAmount,
            Long preferredReceivableId,
            List<ManualAllocationInput> manualAllocations,
            String rawNote) {
        requireAuthenticated(actor);

        Map<String, String> errors = new LinkedHashMap<>();
        if (clientUuid == null) {
            errors.put("client_uuid", "client_uuid wajib diisi untuk idempotensi pembayaran.");
        }
        if (customerId == null || customerId <= 0L) {
            errors.put("customer_id", "Pelanggan wajib dipilih.");
        }
        if (rawAmount == null || rawAmount <= 0L) {
            errors.put("amount", "Nominal pembayaran bon harus lebih besar dari Rp0.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan pembayaran maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidCreditInputException("Data pembayaran bon tidak valid.", errors);
        }

        long amount = rawAmount;
        String requestHash = computePaymentHash(
                businessUnitId, customerId, amount, preferredReceivableId, manualAllocations, note);

        Optional<ReceivablePayment> existing = repository.findPaymentGroupByClientUuid(clientUuid);
        if (existing.isPresent()) {
            ReceivablePayment found = existing.get();
            if (found.requestHash().equals(requestHash)) {
                return new CreatePaymentResult(found, true);
            }
            throw new CreditConflictException(
                    "IDEMPOTENCY_CONFLICT",
                    "client_uuid sudah dipakai untuk pembayaran bon lain dengan isi berbeda.");
        }

        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }

        Customer customer = repository.findCustomerById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));

        List<ReceivablePayment.AllocationDetail> plannedAllocations =
                manualAllocations != null && !manualAllocations.isEmpty()
                        ? planManualAllocations(customerId, amount, manualAllocations)
                        : planAutoAllocations(customerId, amount, preferredReceivableId);

        // AC-CRD-011: Kelompokkan alokasi berdasarkan unit usaha asal bon agar penerimaan & kas terpisah per unit.
        Map<UUID, List<ReceivablePayment.AllocationDetail>> byUnit = new LinkedHashMap<>();
        for (ReceivablePayment.AllocationDetail alloc : plannedAllocations) {
            byUnit.computeIfAbsent(alloc.businessUnitId(), k -> new ArrayList<>()).add(alloc);
        }

        List<CreditRepository.UnitAllocationGroup> unitGroups = new ArrayList<>();
        for (Map.Entry<UUID, List<ReceivablePayment.AllocationDetail>> entry : byUnit.entrySet()) {
            long unitSum = entry.getValue().stream()
                    .mapToLong(ReceivablePayment.AllocationDetail::amount)
                    .sum();
            unitGroups.add(new CreditRepository.UnitAllocationGroup(entry.getKey(), unitSum, entry.getValue()));
        }

        Instant now = clock.instant();
        CreditRepository.RecordedPaymentBatch recorded = repository.recordPaymentBatch(
                clientUuid,
                requestHash,
                customer.id(),
                customer.name(),
                now,
                actor.userId(),
                note,
                unitGroups,
                now);

        // Catat audit & terbitkan event penerimaan kas per unit asal bon untuk FIN (#11)
        for (CreditRepository.RecordedUnitPayment unitPay : recorded.recordedUnitPayments()) {
            auditApi.record(new AuditEntryCommand(
                    actor.userId(),
                    unitPay.businessUnitId(),
                    "RECEIVABLE_PAYMENT_RECORDED",
                    "receivable_payment",
                    String.valueOf(unitPay.paymentId()),
                    null,
                    "{\"customer_id\":" + customer.id()
                            + ",\"amount\":" + unitPay.amount()
                            + ",\"remaining_customer_total\":" + recorded.responsePayment().remainingCustomerTotal() + "}",
                    note));

            eventPublisher.publishEvent(new ReceivablePaymentRecordedEvent(
                    unitPay.paymentId(),
                    clientUuid,
                    unitPay.businessUnitId(),
                    customer.id(),
                    customer.name(),
                    unitPay.amount(),
                    now,
                    actor.userId(),
                    note));
        }

        return new CreatePaymentResult(recorded.responsePayment(), false);
    }

    @Transactional(readOnly = true)
    public CreditPage<ReceivablePayment> listPayments(
            AuthenticatedSession actor,
            UUID businessUnitId,
            Long customerId,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage) {
        requireAuthenticated(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        Instant fromInstant = from == null ? null : from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant toExclusive = to == null ? null : to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        return repository.searchPayments(
                businessUnitId,
                customerId,
                fromInstant,
                toExclusive,
                Math.max(1, page),
                Math.min(100, Math.max(1, perPage)));
    }

    // -------------------------------------------------------------------------
    // Integrasi Event dari SAL (dalam transaksi atomik yang sama, CON-03)
    // -------------------------------------------------------------------------

    @Transactional
    public void handleSaleCompleted(SaleCompletedEvent event) {
        if (event.bonAmount() <= 0L) {
            return;
        }
        if (event.customerId() == null) {
            throw new InvalidCreditInputException(
                    "Pelanggan wajib dipilih untuk penjualan dengan porsi bon.",
                    Map.of("customer_id", "Pelanggan wajib diisi."));
        }
        Customer customer = repository.findCustomerById(event.customerId())
                .orElseThrow(() -> new CustomerNotFoundException(event.customerId()));
        if (!customer.active()) {
            throw new CreditConflictException(
                    "INACTIVE_CUSTOMER", "Pelanggan \"" + customer.name() + "\" sedang nonaktif dan tidak dapat menambah bon.");
        }
        Receivable created = repository.createReceivable(
                event.businessUnitId(),
                customer.id(),
                event.saleId(),
                event.saleNumber(),
                event.bonAmount(),
                event.soldAt());
        salesApi.attachReceivableId(event.saleId(), created.id());
    }

    @Transactional
    public void handleSaleCancelled(SaleCancelledEvent event) {
        Optional<Receivable> existing = repository.findReceivableBySaleId(event.saleId());
        if (existing.isEmpty()) {
            return;
        }
        Receivable rec = existing.get();
        if (rec.paidAmount() > 0L) {
            throw new CreditConflictException(
                    "CANNOT_CANCEL_PAID_RECEIVABLE",
                    "Transaksi bon yang sudah memiliki pembayaran piutang tidak dapat dibatalkan langsung.");
        }
        repository.markReceivableCancelled(rec.id(), event.cancelledAt());
    }

    @Transactional
    public void handleSaleCorrected(SaleCorrectedEvent event) {
        Optional<Receivable> existingOpt = repository.findReceivableBySaleId(event.saleId());
        if (existingOpt.isEmpty()) {
            if (event.newBonAmount() > 0L) {
                if (event.newCustomerId() == null) {
                    throw new InvalidCreditInputException(
                            "Pelanggan wajib dipilih untuk koreksi penjualan bon.",
                            Map.of("customer_id", "Pelanggan wajib diisi."));
                }
                repository.findCustomerById(event.newCustomerId())
                        .orElseThrow(() -> new CustomerNotFoundException(event.newCustomerId()));
                Receivable created = repository.createReceivable(
                        event.businessUnitId(),
                        event.newCustomerId(),
                        event.saleId(),
                        event.saleNumber(),
                        event.newBonAmount(),
                        event.correctedAt());
                salesApi.attachReceivableId(event.saleId(), created.id());
            }
            return;
        }

        Receivable rec = existingOpt.get();
        if (rec.paidAmount() > 0L && event.newBonAmount() < rec.paidAmount()) {
            throw new CreditConflictException(
                    "RECEIVABLE_CONFLICT",
                    "Nilai bon baru (Rp" + event.newBonAmount() + ") lebih kecil dari pembayaran yang sudah masuk (Rp"
                            + rec.paidAmount() + ").");
        }
        if (event.newBonAmount() <= 0L) {
            if (rec.paidAmount() > 0L) {
                throw new CreditConflictException(
                        "RECEIVABLE_CONFLICT",
                        "Bon yang sudah memiliki pembayaran tidak dapat diubah menjadi 0.");
            }
            repository.markReceivableCancelled(rec.id(), event.correctedAt());
        } else {
            long targetCustomerId = event.newCustomerId() != null ? event.newCustomerId() : rec.customerId();
            repository.findCustomerById(targetCustomerId)
                    .orElseThrow(() -> new CustomerNotFoundException(targetCustomerId));
            repository.updateReceivableForSaleCorrection(
                    rec.id(), event.newBonAmount(), targetCustomerId, event.correctedAt());
        }
    }

    // -------------------------------------------------------------------------
    // Perencanaan Alokasi (Decision Log #1)
    // -------------------------------------------------------------------------

    private List<ReceivablePayment.AllocationDetail> planAutoAllocations(
            long customerId, long amount, Long preferredReceivableId) {
        List<Receivable> openOldestFirst = repository.findOpenReceivablesByCustomerOldestFirst(customerId);
        if (openOldestFirst.isEmpty()) {
            throw new CreditConflictException(
                    "OVER_PAYMENT",
                    "Pelanggan tidak memiliki sisa bon terbuka. Pembayaran Rp" + amount + " melebihi sisa bon Rp0.");
        }

        List<Receivable> ordered = new ArrayList<>();
        if (preferredReceivableId != null) {
            Receivable preferred = repository.findReceivableById(preferredReceivableId)
                    .orElseThrow(() -> new ReceivableNotFoundException(preferredReceivableId));
            if (preferred.customerId() != customerId) {
                throw new InvalidCreditInputException(
                        "Piutang terpilih bukan milik pelanggan tersebut.",
                        Map.of("preferred_receivable_id", "Piutang harus milik pelanggan yang sama."));
            }
            if (!"open".equals(preferred.status()) && !"partial".equals(preferred.status())) {
                throw new CreditConflictException(
                        "OVER_PAYMENT",
                        "Piutang #" + preferredReceivableId + " sudah lunas atau dibatalkan.");
            }
            ordered.add(preferred);
            for (Receivable other : openOldestFirst) {
                if (!other.id().equals(preferred.id())) {
                    ordered.add(other);
                }
            }
        } else {
            ordered.addAll(openOldestFirst);
        }

        long totalOpen = ordered.stream().mapToLong(Receivable::remainingAmount).sum();
        if (amount > totalOpen) {
            throw new CreditConflictException(
                    "OVER_PAYMENT",
                    "Pembayaran Rp" + amount + " melebihi total sisa bon Rp" + totalOpen + ".");
        }

        List<ReceivablePayment.AllocationDetail> allocations = new ArrayList<>();
        long left = amount;
        for (Receivable rec : ordered) {
            if (left <= 0L) break;
            long take = Math.min(left, rec.remainingAmount());
            if (take > 0L) {
                allocations.add(new ReceivablePayment.AllocationDetail(rec.id(), rec.businessUnitId(), take));
                left -= take;
            }
        }
        return allocations;
    }

    private List<ReceivablePayment.AllocationDetail> planManualAllocations(
            long customerId, long amount, List<ManualAllocationInput> manualAllocations) {
        long sum = 0L;
        Map<Long, Long> requestedByReceivable = new LinkedHashMap<>();
        for (int i = 0; i < manualAllocations.size(); i++) {
            ManualAllocationInput entry = manualAllocations.get(i);
            if (entry == null || entry.receivableId() <= 0L || entry.amount() <= 0L) {
                throw new InvalidCreditInputException(
                        "Rincian alokasi manual tidak valid.",
                        Map.of("allocations[" + i + "]", "receivable_id dan amount harus bernilai positif."));
            }
            sum = Math.addExact(sum, entry.amount());
            requestedByReceivable.merge(entry.receivableId(), entry.amount(), Math::addExact);
        }
        if (sum != amount) {
            throw new InvalidCreditInputException(
                    "Jumlah total alokasi (Rp" + sum + ") harus sama dengan nominal pembayaran (Rp" + amount + ").",
                    Map.of("allocations", "Jumlah alokasi harus sama dengan nominal pembayaran."));
        }

        List<ReceivablePayment.AllocationDetail> result = new ArrayList<>();
        for (Map.Entry<Long, Long> e : requestedByReceivable.entrySet()) {
            long recId = e.getKey();
            long allocAmt = e.getValue();
            Receivable rec = repository.findReceivableById(recId)
                    .orElseThrow(() -> new ReceivableNotFoundException(recId));
            if (rec.customerId() != customerId) {
                throw new InvalidCreditInputException(
                        "Alokasi merujuk piutang milik pelanggan berbeda.",
                        Map.of("allocations", "Piutang #" + recId + " bukan milik pelanggan yang dipilih."));
            }
            if ((!"open".equals(rec.status()) && !"partial".equals(rec.status()))
                    || allocAmt > rec.remainingAmount()) {
                throw new CreditConflictException(
                        "OVER_PAYMENT",
                        "Alokasi Rp" + allocAmt + " melebihi sisa bon #" + recId + " (Rp" + rec.remainingAmount() + ").");
            }
            result.add(new ReceivablePayment.AllocationDetail(rec.id(), rec.businessUnitId(), allocAmt));
        }
        return result;
    }

    private static void requireAuthenticated(AuthenticatedSession actor) {
        if (actor == null) {
            throw new CreditForbiddenException("Sesi pengguna tidak valid.");
        }
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String computePaymentHash(
            UUID businessUnitId,
            Long customerId,
            long amount,
            Long preferredReceivableId,
            List<ManualAllocationInput> manualAllocations,
            String note) {
        StringBuilder sb = new StringBuilder();
        sb.append("u=").append(businessUnitId)
                .append(";c=").append(customerId)
                .append(";a=").append(amount)
                .append(";p=").append(preferredReceivableId)
                .append(";n=").append(note).append(';');
        if (manualAllocations != null) {
            for (ManualAllocationInput m : manualAllocations) {
                sb.append("m=").append(m.receivableId()).append(':').append(m.amount()).append(';');
            }
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(sb.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
