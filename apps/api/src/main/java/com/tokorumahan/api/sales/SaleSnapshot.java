package com.tokorumahan.api.sales;

import java.time.Instant;
import java.util.UUID;

/** Ringkasan publik transaksi penjualan untuk modul lain (CRD, FIN, OPS, RPT). */
public record SaleSnapshot(
        long id,
        String saleNumber,
        UUID businessUnitId,
        long cashierId,
        String cashierName,
        Long customerId,
        String customerName,
        Instant soldAt,
        long totalAmount,
        long cashAmount,
        long bonAmount,
        String status,
        Long receivableId) {}
