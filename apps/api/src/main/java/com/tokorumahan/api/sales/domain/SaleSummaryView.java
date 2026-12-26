package com.tokorumahan.api.sales.domain;

import java.time.Instant;
import java.util.UUID;

/** Ringkasan transaksi penjualan untuk daftar riwayat (GET /sales). */
public record SaleSummaryView(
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
        int correctionCount) {}
