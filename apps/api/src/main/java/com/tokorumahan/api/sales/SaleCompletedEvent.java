package com.tokorumahan.api.sales;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event yang diterbitkan secara atomik ketika transaksi penjualan berhasil disimpan.
 * Dikonsumsi oleh modul FIN (untuk {@code cashAmount > 0}) dan CRD (untuk {@code bonAmount > 0})
 * tanpa menciptakan dependensi siklik antarmodul (CON-03, CON-06).
 */
public record SaleCompletedEvent(
        long saleId,
        String saleNumber,
        UUID businessUnitId,
        Long customerId,
        String customerName,
        long totalAmount,
        long cashAmount,
        long bonAmount,
        Instant soldAt,
        long actorUserId,
        String note) {}
