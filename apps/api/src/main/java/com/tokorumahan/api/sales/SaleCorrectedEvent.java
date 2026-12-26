package com.tokorumahan.api.sales;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event yang diterbitkan ketika transaksi penjualan dikoreksi secara beralasan.
 * Membawa nilai pembayaran lama dan baru untuk penyesuaian FIN dan CRD.
 */
public record SaleCorrectedEvent(
        long saleId,
        String saleNumber,
        UUID businessUnitId,
        Long oldCustomerId,
        Long newCustomerId,
        String newCustomerName,
        long oldTotalAmount,
        long newTotalAmount,
        long oldCashAmount,
        long newCashAmount,
        long oldBonAmount,
        long newBonAmount,
        Instant correctedAt,
        long actorUserId,
        String reason) {}
