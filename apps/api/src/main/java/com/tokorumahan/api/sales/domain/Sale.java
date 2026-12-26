package com.tokorumahan.api.sales.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Agregat domain transaksi penjualan lengkap (CON-01..05, CON-08). */
public record Sale(
        Long id,
        String saleNumber,
        UUID clientUuid,
        String requestHash,
        UUID businessUnitId,
        long cashierId,
        String cashierName,
        Long customerId,
        String customerName,
        Instant soldAt,
        String deviceId,
        long totalAmount,
        String status,
        int currentRevision,
        Long receivableId,
        boolean stockReviewFlagged,
        String note,
        List<SaleItem> items,
        SalePayment payment,
        String cancellationReason,
        Long cancelledBy,
        Instant cancelledAt,
        List<SaleCorrection> corrections) {}
