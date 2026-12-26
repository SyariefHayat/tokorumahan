package com.tokorumahan.api.operations.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.finance.FinanceApi;
import com.tokorumahan.api.finance.UnitCashSummary;
import com.tokorumahan.api.inventory.InventoryApi;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.operations.OperationsApi;
import com.tokorumahan.api.operations.domain.ClosingSummary;
import com.tokorumahan.api.operations.domain.DailyOperation;
import com.tokorumahan.api.operations.domain.DailyOperationNotFoundException;
import com.tokorumahan.api.operations.domain.InvalidOperationsInputException;
import com.tokorumahan.api.operations.domain.OperationsConflictException;
import com.tokorumahan.api.operations.domain.OperationsForbiddenException;
import com.tokorumahan.api.operations.domain.OperationsPage;
import com.tokorumahan.api.operations.domain.OperationsRepository;
import com.tokorumahan.api.sales.DailySalesSummary;
import com.tokorumahan.api.sales.SalesApi;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Layanan domain modul Operasional Harian (OPS): buka hari & saldo awal, tandai hari tidak beroperasi,
 * ringkasan penutupan lintas modul (SAL + FIN + INV), penutupan dengan rekonsiliasi kas fisik & selisih,
 * serta koreksi historis append-only khusus Pemilik (REQ-F-OPS-001..012, AC-OPS-001..013,
 * CON-01..04, CON-10, CON-12..13).
 */
@Service
public class OperationsService implements OperationsApi {

    private static final String STATUS_OPEN = "open";
    private static final String STATUS_CLOSED = "closed";
    private static final String STATUS_NON_OPERATIONAL = "non_operational";

    private final OperationsRepository repository;
    private final MasterApi masterApi;
    private final SalesApi salesApi;
    private final InventoryApi inventoryApi;
    private final FinanceApi financeApi;
    private final AuditApi auditApi;
    private final Clock clock;

    public OperationsService(
            OperationsRepository repository,
            MasterApi masterApi,
            SalesApi salesApi,
            InventoryApi inventoryApi,
            FinanceApi financeApi,
            AuditApi auditApi,
            Clock clock) {
        this.repository = repository;
        this.masterApi = masterApi;
        this.salesApi = salesApi;
        this.inventoryApi = inventoryApi;
        this.financeApi = financeApi;
        this.auditApi = auditApi;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findOperationStatus(UUID businessUnitId, LocalDate operationDate) {
        if (businessUnitId == null || operationDate == null) {
            return Optional.empty();
        }
        return repository.findByUnitAndDate(businessUnitId, operationDate).map(DailyOperation::status);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isDayClosed(UUID businessUnitId, LocalDate operationDate) {
        return findOperationStatus(businessUnitId, operationDate)
                .map(STATUS_CLOSED::equals)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public OperationsPage<DailyOperation> listDailyOperations(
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
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidOperationsInputException(
                    "Rentang tanggal tidak valid.",
                    Map.of("from", "Tanggal mulai tidak boleh melebihi tanggal akhir."));
        }
        return repository.search(
                businessUnitId,
                from,
                to,
                Math.max(1, page),
                Math.min(100, Math.max(1, perPage)));
    }

    @Transactional
    public DailyOperation openDailyOperation(
            AuthenticatedSession actor,
            UUID businessUnitId,
            LocalDate operationDate,
            Long rawOpeningBalance,
            String rawNote) {
        requireOwner(actor);

        Map<String, String> errors = new LinkedHashMap<>();
        if (businessUnitId == null) {
            errors.put("business_unit_id", "Unit usaha wajib dipilih.");
        }
        if (operationDate == null) {
            errors.put("operation_date", "Tanggal operasional wajib diisi.");
        }
        if (rawOpeningBalance == null || rawOpeningBalance < 0L) {
            errors.put("opening_balance", "Saldo awal harus berupa bilangan bulat minimal Rp0.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidOperationsInputException("Data pembukaan operasional harian tidak valid.", errors);
        }

        masterApi.requireBusinessUnit(businessUnitId);

        Optional<DailyOperation> existing = repository.findByUnitAndDate(businessUnitId, operationDate);
        if (existing.isPresent()) {
            DailyOperation op = existing.get();
            if (STATUS_CLOSED.equals(op.status())) {
                throw new OperationsConflictException(
                        "DAY_CLOSED",
                        "Operasional harian unit usaha pada tanggal " + operationDate + " sudah ditutup.");
            }
            if (STATUS_NON_OPERATIONAL.equals(op.status())) {
                throw new OperationsConflictException(
                        "ALREADY_OPEN",
                        "Tanggal " + operationDate + " sudah ditandai tidak beroperasi untuk unit usaha ini.");
            }
            throw new OperationsConflictException(
                    "ALREADY_OPEN",
                    "Operasional harian unit usaha pada tanggal " + operationDate + " sudah dibuka.");
        }

        long openingBalance = rawOpeningBalance;
        Instant now = clock.instant();
        DailyOperation created = repository.create(
                new DailyOperation(
                        null,
                        businessUnitId,
                        operationDate,
                        STATUS_OPEN,
                        openingBalance,
                        null,
                        null,
                        null,
                        null,
                        note,
                        actor.userId(),
                        now,
                        null,
                        null,
                        List.of()),
                now);

        financeApi.recordOpeningBalance(
                businessUnitId,
                operationDate,
                openingBalance,
                actor.userId(),
                created.id(),
                note != null ? note : "Saldo awal operasional harian");

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                "DAILY_OPERATION_OPENED",
                "daily_operation",
                String.valueOf(created.id()),
                null,
                "{\"status\":\"open\",\"operation_date\":\"" + operationDate
                        + "\",\"opening_balance\":" + openingBalance + "}",
                note));

        return created;
    }

    @Transactional
    public DailyOperation markNonOperational(
            AuthenticatedSession actor,
            UUID businessUnitId,
            LocalDate operationDate,
            String rawNote) {
        requireOwner(actor);

        Map<String, String> errors = new LinkedHashMap<>();
        if (businessUnitId == null) {
            errors.put("business_unit_id", "Unit usaha wajib dipilih.");
        }
        if (operationDate == null) {
            errors.put("operation_date", "Tanggal operasional wajib diisi.");
        }
        String note = normalizeOptional(rawNote);
        if (note != null && note.length() > 500) {
            errors.put("note", "Catatan maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidOperationsInputException("Data hari tidak beroperasi tidak valid.", errors);
        }

        masterApi.requireBusinessUnit(businessUnitId);

        Optional<DailyOperation> existing = repository.findByUnitAndDate(businessUnitId, operationDate);
        if (existing.isPresent()) {
            if (STATUS_CLOSED.equals(existing.get().status())) {
                throw new OperationsConflictException(
                        "DAY_CLOSED",
                        "Operasional harian unit usaha pada tanggal " + operationDate + " sudah ditutup.");
            }
            throw new OperationsConflictException(
                    "ALREADY_OPEN",
                    "Unit usaha pada tanggal " + operationDate + " sudah memiliki catatan operasional.");
        }

        Instant now = clock.instant();
        DailyOperation created = repository.create(
                new DailyOperation(
                        null,
                        businessUnitId,
                        operationDate,
                        STATUS_NON_OPERATIONAL,
                        0L,
                        null,
                        null,
                        null,
                        null,
                        note,
                        actor.userId(),
                        now,
                        actor.userId(),
                        now,
                        List.of()),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                businessUnitId,
                "DAILY_OPERATION_NON_OPERATIONAL",
                "daily_operation",
                String.valueOf(created.id()),
                null,
                "{\"status\":\"non_operational\",\"operation_date\":\"" + operationDate + "\"}",
                note));

        return created;
    }

    @Transactional(readOnly = true)
    public ClosingSummary getClosingSummary(AuthenticatedSession actor, long dailyOperationId) {
        requireOwner(actor);
        DailyOperation op = repository.findById(dailyOperationId)
                .orElseThrow(() -> new DailyOperationNotFoundException(dailyOperationId));
        return computeClosingSummary(op);
    }

    @Transactional
    public DailyOperation closeDailyOperation(
            AuthenticatedSession actor,
            long dailyOperationId,
            Long rawPhysicalCash,
            String rawDifferenceReason,
            Boolean confirmPendingSync) {
        requireOwner(actor);

        DailyOperation op = repository.findById(dailyOperationId)
                .orElseThrow(() -> new DailyOperationNotFoundException(dailyOperationId));
        if (STATUS_CLOSED.equals(op.status())) {
            throw new OperationsConflictException(
                    "DAY_CLOSED", "Operasional harian #" + dailyOperationId + " sudah ditutup.");
        }
        if (!STATUS_OPEN.equals(op.status())) {
            throw new OperationsConflictException(
                    "NOT_OPEN", "Hanya operasional harian berstatus buka yang dapat ditutup.");
        }

        Map<String, String> errors = new LinkedHashMap<>();
        if (rawPhysicalCash == null || rawPhysicalCash < 0L) {
            errors.put("physical_cash", "Kas fisik harus berupa bilangan bulat minimal Rp0.");
        }
        String diffReason = normalizeOptional(rawDifferenceReason);
        if (diffReason != null && diffReason.length() > 500) {
            errors.put("difference_reason", "Alasan selisih kas maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidOperationsInputException("Data penutupan harian tidak valid.", errors);
        }

        ClosingSummary summary = computeClosingSummary(op);
        if (summary.pendingSyncCount() > 0 && !Boolean.TRUE.equals(confirmPendingSync)) {
            throw new OperationsConflictException(
                    "PENDING_SYNC",
                    "Masih ada " + summary.pendingSyncCount()
                            + " transaksi offline yang belum tersinkronisasi. Konfirmasi terlebih dahulu sebelum menutup hari.");
        }

        long expectedCash = summary.expectedCash();
        long physicalCash = rawPhysicalCash;
        long cashDifference = physicalCash - expectedCash;

        if (cashDifference != 0L && diffReason == null) {
            throw new InvalidOperationsInputException(
                    "Alasan selisih kas wajib diisi bila kas fisik berbeda dari kas seharusnya.",
                    Map.of("difference_reason", "Alasan selisih kas wajib diisi."));
        }

        Instant now = clock.instant();
        DailyOperation closed = repository.saveClosing(
                op.id(),
                expectedCash,
                physicalCash,
                cashDifference,
                cashDifference == 0L ? null : diffReason,
                actor.userId(),
                now);

        if (cashDifference != 0L) {
            financeApi.recordCashDifference(
                    op.businessUnitId(),
                    op.operationDate(),
                    cashDifference,
                    actor.userId(),
                    "daily_operation",
                    op.id(),
                    diffReason);
        }

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                op.businessUnitId(),
                "DAILY_OPERATION_CLOSED",
                "daily_operation",
                String.valueOf(op.id()),
                "{\"status\":\"open\"}",
                "{\"status\":\"closed\",\"expected_cash\":" + expectedCash
                        + ",\"physical_cash\":" + physicalCash
                        + ",\"cash_difference\":" + cashDifference + "}",
                cashDifference == 0L ? "Tutup hari tanpa selisih kas" : diffReason));

        return closed;
    }

    @Transactional
    public DailyOperation correctDailyOperation(
            AuthenticatedSession actor,
            long dailyOperationId,
            String rawReason,
            Long newOpeningBalanceOpt,
            Long newPhysicalCashOpt,
            String rawDifferenceReason) {
        requireOwner(actor);

        DailyOperation op = repository.findById(dailyOperationId)
                .orElseThrow(() -> new DailyOperationNotFoundException(dailyOperationId));
        if (!STATUS_CLOSED.equals(op.status())) {
            throw new OperationsConflictException(
                    "NOT_CLOSED",
                    "Koreksi hanya dapat dilakukan pada operasional harian yang sudah berstatus tutup.");
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String reason = normalizeOptional(rawReason);
        if (reason == null || reason.length() > 500) {
            errors.put("reason", "Alasan koreksi wajib diisi (maksimal 500 karakter).");
        }
        if (newOpeningBalanceOpt == null && newPhysicalCashOpt == null && rawDifferenceReason == null) {
            errors.put("reason", "Minimal satu nilai koreksi (saldo awal, kas fisik, atau alasan selisih) harus diubah.");
        }
        if (newOpeningBalanceOpt != null && newOpeningBalanceOpt < 0L) {
            errors.put("opening_balance", "Saldo awal tidak boleh bernilai negatif.");
        }
        if (newPhysicalCashOpt != null && newPhysicalCashOpt < 0L) {
            errors.put("physical_cash", "Kas fisik tidak boleh bernilai negatif.");
        }
        String normalizedDiffReasonInput = rawDifferenceReason != null ? normalizeOptional(rawDifferenceReason) : null;
        if (normalizedDiffReasonInput != null && normalizedDiffReasonInput.length() > 500) {
            errors.put("difference_reason", "Alasan selisih kas maksimal 500 karakter.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidOperationsInputException("Data koreksi operasional harian tidak valid.", errors);
        }

        long oldOpening = op.openingBalance();
        long oldExpected = op.expectedCash() != null ? op.expectedCash() : 0L;
        long oldPhysical = op.physicalCash() != null ? op.physicalCash() : 0L;
        long oldDifference = op.cashDifference() != null ? op.cashDifference() : 0L;

        long newOpening = newOpeningBalanceOpt != null ? newOpeningBalanceOpt : oldOpening;
        long openingDelta = newOpening - oldOpening;
        long newExpected = oldExpected + openingDelta;
        long newPhysical = newPhysicalCashOpt != null ? newPhysicalCashOpt : oldPhysical;
        long newDifference = newPhysical - newExpected;

        String newDiffReason;
        if (newDifference == 0L) {
            newDiffReason = normalizedDiffReasonInput;
        } else {
            newDiffReason = rawDifferenceReason != null ? normalizedDiffReasonInput : op.differenceReason();
            if (newDiffReason == null) {
                throw new InvalidOperationsInputException(
                        "Alasan selisih kas wajib diisi bila hasil koreksi menyisakan selisih kas.",
                        Map.of("difference_reason", "Alasan selisih kas wajib diisi."));
            }
        }

        String beforeState = buildStateJson(oldOpening, oldExpected, oldPhysical, oldDifference, op.differenceReason());
        String afterState = buildStateJson(newOpening, newExpected, newPhysical, newDifference, newDiffReason);

        if (openingDelta != 0L) {
            financeApi.recordOpeningBalance(
                    op.businessUnitId(),
                    op.operationDate(),
                    openingDelta,
                    actor.userId(),
                    op.id(),
                    "Koreksi saldo awal operasional #" + op.id() + ": " + reason);
        }

        long diffDelta = newDifference - oldDifference;
        if (diffDelta != 0L) {
            financeApi.recordCashDifference(
                    op.businessUnitId(),
                    op.operationDate(),
                    diffDelta,
                    actor.userId(),
                    "daily_operation_correction",
                    op.id(),
                    "Koreksi selisih kas operasional #" + op.id() + ": " + reason);
        }

        Instant now = clock.instant();
        DailyOperation corrected = repository.saveCorrection(
                op.id(),
                newOpening,
                newExpected,
                newPhysical,
                newDifference,
                newDiffReason,
                reason,
                beforeState,
                afterState,
                actor.userId(),
                now);

        auditApi.record(new AuditEntryCommand(
                actor.userId(),
                op.businessUnitId(),
                "DAILY_OPERATION_CORRECTED",
                "daily_operation",
                String.valueOf(op.id()),
                beforeState,
                afterState,
                reason));

        return corrected;
    }

    private ClosingSummary computeClosingSummary(DailyOperation op) {
        DailySalesSummary sales = salesApi.summarizeDailySales(op.businessUnitId(), op.operationDate());
        UnitCashSummary cash = financeApi.getUnitCashSummary(
                op.businessUnitId(), op.operationDate(), op.operationDate());
        int lowOrEmptyStockCount = inventoryApi.countLowOrEmptyStock(op.businessUnitId());
        int pendingSyncCount = 0;

        long transfersNet = cash.transfersIn() - cash.transfersOut();
        // cash.balance() dari FIN sudah menyertakan opening_balance (AC-FIN-003), jadi tidak dihitung ganda.
        // Kurangi cashDifference agar kas seharusnya selalu merepresentasikan saldo pra-rekonsiliasi.
        long expectedCash = cash.balance() - cash.cashDifference();

        return new ClosingSummary(
                op.id(),
                op.businessUnitId(),
                op.operationDate(),
                op.openingBalance(),
                sales.transactionCount(),
                sales.totalSales(),
                cash.cashSales(),
                cash.receivablePayments(),
                sales.bonCreated(),
                cash.expenses(),
                cash.ownerWithdrawals(),
                cash.stockPurchases(),
                transfersNet,
                expectedCash,
                lowOrEmptyStockCount,
                pendingSyncCount);
    }

    private static String buildStateJson(
            long openingBalance,
            long expectedCash,
            long physicalCash,
            long cashDifference,
            String differenceReason) {
        String reasonJson = differenceReason == null ? "null" : "\"" + escapeJson(differenceReason) + "\"";
        return "{\"opening_balance\":" + openingBalance
                + ",\"expected_cash\":" + expectedCash
                + ",\"physical_cash\":" + physicalCash
                + ",\"cash_difference\":" + cashDifference
                + ",\"difference_reason\":" + reasonJson + "}";
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static void requireAuthenticated(AuthenticatedSession actor) {
        if (actor == null) {
            throw new OperationsForbiddenException("Sesi pengguna tidak valid.");
        }
    }

    private static void requireOwner(AuthenticatedSession actor) {
        if (actor == null || !actor.isOwner()) {
            throw new OperationsForbiddenException("Fitur operasional harian ini hanya diizinkan untuk Pemilik.");
        }
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
