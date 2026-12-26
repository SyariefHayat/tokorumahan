package com.tokorumahan.api.finance.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.credit.ReceivablePaymentRecordedEvent;
import com.tokorumahan.api.finance.ExpenseRecordedEvent;
import com.tokorumahan.api.finance.FinanceApi;
import com.tokorumahan.api.finance.UnitCashSummary;
import com.tokorumahan.api.finance.domain.CashTransaction;
import com.tokorumahan.api.finance.domain.CashTransfer;
import com.tokorumahan.api.finance.domain.Expense;
import com.tokorumahan.api.finance.domain.FinanceConflictException;
import com.tokorumahan.api.finance.domain.FinanceForbiddenException;
import com.tokorumahan.api.finance.domain.FinancePage;
import com.tokorumahan.api.finance.domain.FinanceRepository;
import com.tokorumahan.api.finance.domain.IdempotentResult;
import com.tokorumahan.api.finance.domain.InvalidFinanceInputException;
import com.tokorumahan.api.finance.domain.OwnerWithdrawal;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.purchasing.StockPurchasePaidEvent;
import com.tokorumahan.api.sales.SaleCancelledEvent;
import com.tokorumahan.api.sales.SaleCompletedEvent;
import com.tokorumahan.api.sales.SaleCorrectedEvent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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
 * Layanan domain modul Finance (FIN): ledger kas append-only per unit usaha, penerimaan dari SAL/CRD,
 * pembayaran kulakan dari PUR, pengeluaran operasional (Pemilik & Kasir), penarikan rumah tangga
 * dan transfer kas antarunit (khusus Pemilik), serta kontrak publik untuk OPS/RPT
 * (REQ-F-FIN-001..015, AC-FIN-001..015, CON-01..04, CON-06, CON-08, CON-10, CON-12..13).
 */
@Service
public class FinanceService implements FinanceApi {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Jakarta");

    private static final Set<String> VALID_TXN_TYPES = Set.of(
            "opening_balance",
            "sale_cash",
            "sale_refund",
            "sale_correction",
            "receivable_payment",
            "stock_purchase",
            "expense",
            "owner_withdrawal",
            "transfer_in",
            "transfer_out",
            "cash_difference");

    private final FinanceRepository repository;
    private final MasterApi masterApi;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public FinanceService(
            FinanceRepository repository,
            MasterApi masterApi,
            AuditApi auditApi,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.repository = repository;
        this.masterApi = masterApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    // -------------------------------------------------------------------------
    // Kontrak publik FinanceApi untuk OPS & RPT
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public void recordOpeningBalance(
            UUID businessUnitId,
            LocalDate operationDate,
            long amount,
            long actorUserId,
            Long dailyOperationId,
            String note) {
        if (amount == 0L) {
            return;
        }
        masterApi.requireBusinessUnit(businessUnitId);
        Instant now = clock.instant();
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        businessUnitId,
                        "opening_balance",
                        amount,
                        operationDate,
                        now,
                        "daily_operation",
                        dailyOperationId,
                        actorUserId,
                        normalizeOptional(note)),
                now);
    }

    @Override
    @Transactional
    public void recordCashDifference(
            UUID businessUnitId,
            LocalDate operationDate,
            long differenceAmount,
            long actorUserId,
            String sourceType,
            Long sourceId,
            String reason) {
        if (differenceAmount == 0L) {
            return;
        }
        masterApi.requireBusinessUnit(businessUnitId);
        String cleanReason = normalizeOptional(reason);
        if (cleanReason == null) {
            throw new InvalidFinanceInputException(
                    "Alasan selisih kas wajib diisi.",
                    Map.of("reason", "Alasan selisih kas wajib diisi."));
        }
        Instant now = clock.instant();
        CashTransaction saved = repository.appendTransaction(
                new CashTransaction(
                        null,
                        businessUnitId,
                        "cash_difference",
                        differenceAmount,
                        operationDate,
                        now,
                        sourceType != null ? sourceType : "cash_difference",
                        sourceId,
                        actorUserId,
                        cleanReason),
                now);
        auditApi.record(new AuditEntryCommand(
                actorUserId,
                businessUnitId,
                "CASH_DIFFERENCE_RECORDED",
                "cash_transaction",
                String.valueOf(saved.id()),
                null,
                "{\"amount\":" + differenceAmount + ",\"operation_date\":\"" + operationDate + "\"}",
                cleanReason));
    }

    @Override
    @Transactional(readOnly = true)
    public UnitCashSummary getUnitCashSummary(UUID businessUnitId, LocalDate from, LocalDate to) {
        BusinessUnitSummary unit = masterApi.requireBusinessUnit(businessUnitId);
        Map<UUID, Map<String, Long>> totals = repository.sumAmountsByUnitAndType(businessUnitId, from, to);
        return buildUnitSummary(unit, totals.getOrDefault(businessUnitId, Map.of()));
    }

    // -------------------------------------------------------------------------
    // Saldo & Buku Kas (khusus Pemilik, CON-10)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<UnitCashSummary> listCashBalances(AuthenticatedSession actor, LocalDate from, LocalDate to) {
        requireOwner(actor);
        List<BusinessUnitSummary> units = masterApi.listBusinessUnits();
        Map<UUID, Map<String, Long>> totals = repository.sumAmountsByUnitAndType(null, from, to);
        return units.stream()
                .map(u -> buildUnitSummary(u, totals.getOrDefault(u.id(), Map.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public FinancePage<CashTransaction> listCashTransactions(
            AuthenticatedSession actor,
            UUID businessUnitId,
            String txnType,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage) {
        requireOwner(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        String normalizedType = normalizeOptional(txnType);
        if (normalizedType != null && !VALID_TXN_TYPES.contains(normalizedType)) {
            throw new InvalidFinanceInputException(
                    "Jenis transaksi kas tidak dikenal.",
                    Map.of("txn_type", "Jenis transaksi kas tidak valid."));
        }
        return repository.searchTransactions(
                businessUnitId,
                normalizedType,
                from,
                to,
                Math.max(1, page),
                Math.min(100, Math.max(1, perPage)));
    }

    // -------------------------------------------------------------------------
    // Pengeluaran Operasional (Pemilik & Kasir, Decision Log D-00)
    // -------------------------------------------------------------------------

    @Transactional
    public IdempotentResult<Expense> recordExpense(
            AuthenticatedSession actor,
            UUID clientUuid,
            UUID businessUnitId,
            Long rawAmount,
            LocalDate expenseDate,
            String rawDescription) {
        requireAuthenticated(actor);

        Map<String, String> errors = new LinkedHashMap<>();
        if (clientUuid == null) {
            errors.put("client_uuid", "client_uuid wajib diisi.");
        }
        if (businessUnitId == null) {
            errors.put("business_unit_id", "Unit usaha wajib dipilih.");
        }
        if (rawAmount == null || rawAmount <= 0L) {
            errors.put("amount", "Nominal pengeluaran harus lebih besar dari Rp0.");
        }
        if (expenseDate == null) {
            errors.put("expense_date", "Tanggal pengeluaran wajib diisi.");
        }
        String description = normalizeOptional(rawDescription);
        if (description == null || description.length() > 500) {
            errors.put("description", "Keterangan pengeluaran wajib diisi (maksimal 500 karakter).");
        }
        if (!errors.isEmpty()) {
            throw new InvalidFinanceInputException("Data pengeluaran operasional tidak valid.", errors);
        }

        long amount = rawAmount;
        String hash = sha256("exp:" + businessUnitId + ":" + amount + ":" + expenseDate + ":" + description);
        Optional<Expense> existing = repository.findExpenseByClientUuid(clientUuid);
        if (existing.isPresent()) {
            if (existing.get().requestHash().equals(hash)) {
                return new IdempotentResult<>(existing.get(), true);
            }
            throw new FinanceConflictException(
                    "IDEMPOTENCY_CONFLICT",
                    "client_uuid sudah dipakai untuk pengeluaran lain dengan isi berbeda.");
        }

        masterApi.requireBusinessUnit(businessUnitId);
        Instant now = clock.instant();

        Expense saved = repository.saveExpense(
                new Expense(null, clientUuid, hash, businessUnitId, amount, expenseDate, description, actor.userId()),
                now);

        repository.appendTransaction(
                new CashTransaction(
                        null,
                        businessUnitId,
                        "expense",
                        -amount,
                        expenseDate,
                        now,
                        "expense",
                        saved.id(),
                        actor.userId(),
                        description),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                "EXPENSE_RECORDED",
                "expense",
                String.valueOf(saved.id()),
                null,
                "{\"amount\":" + amount + ",\"expense_date\":\"" + expenseDate + "\"}",
                description));

        // REQ-F-FIN-014 & Decision Log #7: terbitkan notifikasi dalam aplikasi ke Pemilik
        eventPublisher.publishEvent(new ExpenseRecordedEvent(
                saved.id(), businessUnitId, amount, expenseDate, description, actor.userId(), now));

        return new IdempotentResult<>(saved, false);
    }

    @Transactional(readOnly = true)
    public FinancePage<Expense> listExpenses(
            AuthenticatedSession actor,
            UUID businessUnitId,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage) {
        requireAuthenticated(actor);
        if (businessUnitId != null) {
            masterApi.requireBusinessUnit(businessUnitId);
        }
        // Kasir hanya melihat pengeluaran yang ia catat sendiri (CON-10)
        Long recordedByFilter = actor.isOwner() ? null : actor.userId();
        return repository.searchExpenses(
                businessUnitId,
                recordedByFilter,
                from,
                to,
                Math.max(1, page),
                Math.min(100, Math.max(1, perPage)));
    }

    // -------------------------------------------------------------------------
    // Penarikan Rumah Tangga (Khusus Pemilik, Decision Log D-00)
    // -------------------------------------------------------------------------

    @Transactional
    public IdempotentResult<OwnerWithdrawal> recordWithdrawal(
            AuthenticatedSession actor,
            UUID clientUuid,
            UUID businessUnitId,
            Long rawAmount,
            LocalDate withdrawalDate,
            String rawNote) {
        requireOwner(actor);

        Map<String, String> errors = new LinkedHashMap<>();
        if (clientUuid == null) {
            errors.put("client_uuid", "client_uuid wajib diisi.");
        }
        if (businessUnitId == null) {
            errors.put("business_unit_id", "Unit usaha asal wajib dipilih.");
        }
        if (rawAmount == null || rawAmount <= 0L) {
            errors.put("amount", "Nominal penarikan harus lebih besar dari Rp0.");
        }
        if (withdrawalDate == null) {
            errors.put("withdrawal_date", "Tanggal penarikan wajib diisi.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan penarikan maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidFinanceInputException("Data penarikan rumah tangga tidak valid.", errors);
        }

        long amount = rawAmount;
        String hash = sha256("wd:" + businessUnitId + ":" + amount + ":" + withdrawalDate + ":" + note);
        Optional<OwnerWithdrawal> existing = repository.findWithdrawalByClientUuid(clientUuid);
        if (existing.isPresent()) {
            if (existing.get().requestHash().equals(hash)) {
                return new IdempotentResult<>(existing.get(), true);
            }
            throw new FinanceConflictException(
                    "IDEMPOTENCY_CONFLICT",
                    "client_uuid sudah dipakai untuk penarikan rumah tangga lain dengan isi berbeda.");
        }

        masterApi.requireBusinessUnit(businessUnitId);
        Instant now = clock.instant();

        OwnerWithdrawal saved = repository.saveWithdrawal(
                new OwnerWithdrawal(null, clientUuid, hash, businessUnitId, amount, withdrawalDate, note, actor.userId()),
                now);

        repository.appendTransaction(
                new CashTransaction(
                        null,
                        businessUnitId,
                        "owner_withdrawal",
                        -amount,
                        withdrawalDate,
                        now,
                        "owner_withdrawal",
                        saved.id(),
                        actor.userId(),
                        note != null ? note : "Penarikan rumah tangga"),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                "OWNER_WITHDRAWAL_RECORDED",
                "owner_withdrawal",
                String.valueOf(saved.id()),
                null,
                "{\"amount\":" + amount + ",\"withdrawal_date\":\"" + withdrawalDate + "\"}",
                note));

        return new IdempotentResult<>(saved, false);
    }

    @Transactional(readOnly = true)
    public FinancePage<OwnerWithdrawal> listWithdrawals(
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
        return repository.searchWithdrawals(
                businessUnitId, from, to, Math.max(1, page), Math.min(100, Math.max(1, perPage)));
    }

    // -------------------------------------------------------------------------
    // Transfer Kas Antarunit (Khusus Pemilik, bukan pendapatan/beban, CON-06)
    // -------------------------------------------------------------------------

    @Transactional
    public IdempotentResult<CashTransfer> recordTransfer(
            AuthenticatedSession actor,
            UUID clientUuid,
            UUID fromUnitId,
            UUID toUnitId,
            Long rawAmount,
            LocalDate transferDate,
            String rawNote) {
        requireOwner(actor);

        Map<String, String> errors = new LinkedHashMap<>();
        if (fromUnitId == null) {
            errors.put("from_business_unit_id", "Unit usaha asal wajib dipilih.");
        }
        if (toUnitId == null) {
            errors.put("to_business_unit_id", "Unit usaha tujuan wajib dipilih.");
        }
        if (fromUnitId != null && fromUnitId.equals(toUnitId)) {
            errors.put("to_business_unit_id", "Unit usaha tujuan harus berbeda dari unit usaha asal.");
        }
        if (rawAmount == null || rawAmount <= 0L) {
            errors.put("amount", "Nominal transfer harus lebih besar dari Rp0.");
        }
        if (transferDate == null) {
            errors.put("transfer_date", "Tanggal transfer wajib diisi.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan transfer maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidFinanceInputException("Data transfer kas antarunit tidak valid.", errors);
        }

        long amount = rawAmount;
        String hash = sha256("trf:" + fromUnitId + ":" + toUnitId + ":" + amount + ":" + transferDate + ":" + note);
        if (clientUuid != null) {
            Optional<CashTransfer> existing = repository.findTransferByClientUuid(clientUuid);
            if (existing.isPresent()) {
                if (hash.equals(existing.get().requestHash())) {
                    return new IdempotentResult<>(existing.get(), true);
                }
                throw new FinanceConflictException(
                        "IDEMPOTENCY_CONFLICT",
                        "client_uuid sudah dipakai untuk transfer kas lain dengan isi berbeda.");
            }
        }

        BusinessUnitSummary fromUnit = masterApi.requireBusinessUnit(fromUnitId);
        BusinessUnitSummary toUnit = masterApi.requireBusinessUnit(toUnitId);
        Instant now = clock.instant();

        CashTransfer saved = repository.saveTransfer(
                new CashTransfer(null, clientUuid, hash, fromUnitId, toUnitId, amount, transferDate, note, actor.userId()),
                now);

        String outNote = note != null
                ? "Transfer ke " + toUnit.name() + ": " + note
                : "Transfer ke " + toUnit.name();
        String inNote = note != null
                ? "Transfer dari " + fromUnit.name() + ": " + note
                : "Transfer dari " + fromUnit.name();

        // Pasangan debit & kredit bernilai sama dalam satu transaksi atomik (AC-FIN-009, CON-03)
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        fromUnitId,
                        "transfer_out",
                        -amount,
                        transferDate,
                        now,
                        "cash_transfer",
                        saved.id(),
                        actor.userId(),
                        outNote),
                now);
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        toUnitId,
                        "transfer_in",
                        amount,
                        transferDate,
                        now,
                        "cash_transfer",
                        saved.id(),
                        actor.userId(),
                        inNote),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                fromUnitId,
                "CASH_TRANSFER_RECORDED",
                "cash_transfer",
                String.valueOf(saved.id()),
                null,
                "{\"from\":\"" + fromUnitId + "\",\"to\":\"" + toUnitId + "\",\"amount\":" + amount + "}",
                note));

        return new IdempotentResult<>(saved, false);
    }

    @Transactional(readOnly = true)
    public FinancePage<CashTransfer> listTransfers(
            AuthenticatedSession actor, LocalDate from, LocalDate to, int page, int perPage) {
        requireOwner(actor);
        return repository.searchTransfers(from, to, Math.max(1, page), Math.min(100, Math.max(1, perPage)));
    }

    // -------------------------------------------------------------------------
    // Integrasi Event dari SAL, CRD, dan PUR (atomik dalam transaksi sama)
    // -------------------------------------------------------------------------

    @Transactional
    public void handleSaleCompleted(SaleCompletedEvent event) {
        // AC-FIN-004 & AC-FIN-015: hanya bagian tunai masuk kas; porsi bon TIDAK masuk kas sebelum dibayar
        if (event.cashAmount() <= 0L) {
            return;
        }
        LocalDate opDate = event.soldAt().atZone(BUSINESS_ZONE).toLocalDate();
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        event.businessUnitId(),
                        "sale_cash",
                        event.cashAmount(),
                        opDate,
                        event.soldAt(),
                        "sale",
                        event.saleId(),
                        event.actorUserId(),
                        "Penjualan tunai " + event.saleNumber()),
                clock.instant());
    }

    @Transactional
    public void handleSaleCancelled(SaleCancelledEvent event) {
        if (event.cashRefundAmount() <= 0L) {
            return;
        }
        LocalDate opDate = event.cancelledAt().atZone(BUSINESS_ZONE).toLocalDate();
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        event.businessUnitId(),
                        "sale_refund",
                        -event.cashRefundAmount(),
                        opDate,
                        event.cancelledAt(),
                        "sale_cancel",
                        event.saleId(),
                        event.actorUserId(),
                        "Pembatalan " + event.saleNumber() + ": " + event.reason()),
                clock.instant());
    }

    @Transactional
    public void handleSaleCorrected(SaleCorrectedEvent event) {
        long delta = event.newCashAmount() - event.oldCashAmount();
        if (delta == 0L) {
            return;
        }
        LocalDate opDate = event.correctedAt().atZone(BUSINESS_ZONE).toLocalDate();
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        event.businessUnitId(),
                        "sale_correction",
                        delta,
                        opDate,
                        event.correctedAt(),
                        "sale_correction",
                        event.saleId(),
                        event.actorUserId(),
                        "Koreksi " + event.saleNumber() + ": " + event.reason()),
                clock.instant());
    }

    @Transactional
    public void handleReceivablePaymentRecorded(ReceivablePaymentRecordedEvent event) {
        if (event.amount() <= 0L) {
            return;
        }
        LocalDate opDate = event.paidAt().atZone(BUSINESS_ZONE).toLocalDate();
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        event.businessUnitId(),
                        "receivable_payment",
                        event.amount(),
                        opDate,
                        event.paidAt(),
                        "receivable_payment",
                        event.paymentId(),
                        event.receivedBy(),
                        "Pembayaran bon " + event.customerName()),
                clock.instant());
    }

    @Transactional
    public void handleStockPurchasePaid(StockPurchasePaidEvent event) {
        if (event.totalCost() <= 0L) {
            return;
        }
        repository.appendTransaction(
                new CashTransaction(
                        null,
                        event.businessUnitId(),
                        "stock_purchase",
                        -event.totalCost(),
                        event.purchaseDate(),
                        event.occurredAt(),
                        "stock_purchase",
                        event.purchaseId(),
                        event.actorUserId(),
                        event.note() != null ? "Kulakan #" + event.purchaseId() + ": " + event.note()
                                : "Pembayaran kulakan #" + event.purchaseId()),
                clock.instant());
    }

    private static UnitCashSummary buildUnitSummary(BusinessUnitSummary unit, Map<String, Long> byType) {
        long opening = byType.getOrDefault("opening_balance", 0L);
        long cashSales = byType.getOrDefault("sale_cash", 0L)
                + byType.getOrDefault("sale_refund", 0L)
                + byType.getOrDefault("sale_correction", 0L);
        long receivablePayments = byType.getOrDefault("receivable_payment", 0L);
        long expenses = Math.abs(byType.getOrDefault("expense", 0L));
        long withdrawals = Math.abs(byType.getOrDefault("owner_withdrawal", 0L));
        long transfersIn = byType.getOrDefault("transfer_in", 0L);
        long transfersOut = Math.abs(byType.getOrDefault("transfer_out", 0L));
        long stockPurchases = Math.abs(byType.getOrDefault("stock_purchase", 0L));
        long cashDifference = byType.getOrDefault("cash_difference", 0L);

        long balance = opening
                + cashSales
                + receivablePayments
                - expenses
                - withdrawals
                + transfersIn
                - transfersOut
                - stockPurchases
                + cashDifference;

        return new UnitCashSummary(
                unit.id(),
                unit.code(),
                unit.name(),
                opening,
                balance,
                cashSales,
                receivablePayments,
                expenses,
                withdrawals,
                transfersIn,
                transfersOut,
                stockPurchases,
                cashDifference);
    }

    private static void requireAuthenticated(AuthenticatedSession actor) {
        if (actor == null) {
            throw new FinanceForbiddenException("Sesi pengguna tidak valid.");
        }
    }

    private static void requireOwner(AuthenticatedSession actor) {
        if (actor == null || !actor.isOwner()) {
            throw new FinanceForbiddenException("Fitur keuangan ini hanya diizinkan untuk Pemilik.");
        }
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }
}
