package com.tokorumahan.api.sales;

import java.util.Optional;

/**
 * API publik modul Sales (SAL) untuk dipakai lintas modul oleh CRD, FIN, OPS, RPT, dan SYNC
 * tanpa mengakses tabel internal penjualan secara langsung.
 */
public interface SalesApi {

    /** Mengambil ringkasan penjualan berdasarkan ID. */
    Optional<SaleSnapshot> findSaleSnapshotById(long saleId);

    /** Mengaitkan ID piutang (CRD) ke transaksi penjualan yang memiliki porsi bon. */
    void attachReceivableId(long saleId, long receivableId);
}
