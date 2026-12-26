package com.tokorumahan.api.sales.domain;

import com.tokorumahan.api.sales.DailySalesSummary;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi modul Sales (domain tidak bergantung pada JPA/Spring). */
public interface SaleRepository {

    Optional<Sale> findByClientUuid(UUID clientUuid);

    Optional<Sale> findById(long saleId);

    SalePage<SaleSummaryView> search(SaleSearchFilter filter);

    /** Membuat header penjualan awal (untuk memperoleh ID & sale_number unik dalam transaksi atomik). */
    Sale createHeader(
            String saleNumberPrefix,
            UUID clientUuid,
            String requestHash,
            UUID businessUnitId,
            long cashierId,
            String cashierName,
            Long customerId,
            String customerName,
            Instant soldAt,
            String deviceId,
            String note,
            Instant now);

    /** Menyimpan item & alokasi batch revisi aktif, memperbarui total/flag, dan menyimpan pembayaran. */
    Sale finalizeCreation(
            long saleId,
            long totalAmount,
            boolean stockReviewFlagged,
            List<SaleItem> items,
            SalePayment payment,
            Instant now);

    /** Menandai transaksi dibatalkan dan menulis catatan pembatalan append-only. */
    Sale recordCancellation(
            long saleId,
            String reason,
            long cancelledBy,
            Instant cancelledAt);

    /** Memperbarui revisi transaksi secara append-only dan mencatat riwayat koreksi sebelum/sesudah. */
    Sale recordCorrection(
            long saleId,
            int newRevision,
            long newTotalAmount,
            Long newCustomerId,
            String newCustomerName,
            boolean stockReviewFlagged,
            List<SaleItem> newItems,
            SalePayment newPayment,
            String reason,
            String beforeState,
            String afterState,
            long correctedBy,
            Instant correctedAt);

    /** Mengaitkan ID piutang (CRD) ke penjualan. */
    void attachReceivableId(long saleId, long receivableId, Instant now);

    /** Mengagregasi penjualan selesai pada satu unit dalam rentang waktu [fromInclusive, toExclusive). */
    DailySalesSummary summarizeDailyCompletedSales(UUID businessUnitId, Instant fromInclusive, Instant toExclusive);
}
