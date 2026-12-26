package com.tokorumahan.api.finance.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi modul Finance (tanpa ketergantungan Spring/JPA). */
public interface FinanceRepository {

    CashTransaction appendTransaction(CashTransaction txn, Instant now);

    FinancePage<CashTransaction> searchTransactions(
            UUID businessUnitId,
            String txnType,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage);

    /** Mengagregasi jumlah signed amount per (businessUnitId, txnType) pada rentang tanggal opsional. */
    Map<UUID, Map<String, Long>> sumAmountsByUnitAndType(UUID businessUnitId, LocalDate from, LocalDate to);

    Optional<Expense> findExpenseByClientUuid(UUID clientUuid);

    Expense saveExpense(Expense expense, Instant now);

    FinancePage<Expense> searchExpenses(
            UUID businessUnitId,
            Long recordedBy,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage);

    Optional<OwnerWithdrawal> findWithdrawalByClientUuid(UUID clientUuid);

    OwnerWithdrawal saveWithdrawal(OwnerWithdrawal withdrawal, Instant now);

    FinancePage<OwnerWithdrawal> searchWithdrawals(
            UUID businessUnitId, LocalDate from, LocalDate to, int page, int perPage);

    Optional<CashTransfer> findTransferByClientUuid(UUID clientUuid);

    CashTransfer saveTransfer(CashTransfer transfer, Instant now);

    FinancePage<CashTransfer> searchTransfers(LocalDate from, LocalDate to, int page, int perPage);
}
