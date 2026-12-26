package com.tokorumahan.api.finance;

import java.time.LocalDate;
import java.util.UUID;

/**
 * API publik modul Finance (FIN) untuk dipakai oleh OPS (pembukaan/penutupan & selisih kas)
 * dan RPT (ringkasan kas per unit usaha) tanpa mengakses tabel ledger secara langsung.
 */
public interface FinanceApi {

    /**
     * Mencatat saldo awal operasional harian untuk satu unit usaha (REQ-F-FIN-002, 003).
     * Bila nominal == 0 tidak menulis baris ledger nol.
     */
    void recordOpeningBalance(
            UUID businessUnitId,
            LocalDate operationDate,
            long amount,
            long actorUserId,
            Long dailyOperationId,
            String note);

    /**
     * Mencatat selisih kas saat penutupan/rekonsiliasi harian sebagai aktivitas terpisah
     * {@code cash_difference}, bukan pengeluaran operasional (REQ-F-FIN-011).
     */
    void recordCashDifference(
            UUID businessUnitId,
            LocalDate operationDate,
            long differenceAmount,
            long actorUserId,
            String sourceType,
            Long sourceId,
            String reason);

    /** Mengambil ringkasan saldo dan komponen arus kas untuk satu unit usaha pada rentang tanggal. */
    UnitCashSummary getUnitCashSummary(UUID businessUnitId, LocalDate from, LocalDate to);
}
