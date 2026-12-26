package com.tokorumahan.api.sales;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * API publik modul Sales (SAL) untuk dipakai lintas modul oleh CRD, FIN, OPS, RPT, dan SYNC
 * tanpa mengakses tabel internal penjualan secara langsung.
 */
public interface SalesApi {

    /** Mengambil ringkasan penjualan berdasarkan ID. */
    Optional<SaleSnapshot> findSaleSnapshotById(long saleId);

    /** Mengaitkan ID piutang (CRD) ke transaksi penjualan yang memiliki porsi bon. */
    void attachReceivableId(long saleId, long receivableId);

    /** Mengambil ringkasan penjualan berstatus {@code completed} pada tanggal bisnis WIB tertentu untuk satu unit. */
    DailySalesSummary summarizeDailySales(UUID businessUnitId, LocalDate operationDate);
}
