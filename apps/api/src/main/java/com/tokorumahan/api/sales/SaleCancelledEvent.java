package com.tokorumahan.api.sales;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event yang diterbitkan ketika Pemilik membatalkan transaksi penjualan.
 * Dikonsumsi oleh modul FIN (pembalikan kas tunai {@code sale_refund}) dan CRD (pembatalan piutang).
 */
public record SaleCancelledEvent(
        long saleId,
        String saleNumber,
        UUID businessUnitId,
        Long customerId,
        long cashRefundAmount,
        long bonCancelledAmount,
        Instant cancelledAt,
        long actorUserId,
        String reason) {}
