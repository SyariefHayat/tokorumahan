package com.tokorumahan.api.sales.domain;

import java.time.Instant;

/** Catatan koreksi transaksi penjualan secara append-only (REQ-F-SAL-020, CON-04). */
public record SaleCorrection(
        Long id,
        long saleId,
        String reason,
        String beforeState,
        String afterState,
        long correctedBy,
        Instant correctedAt) {}
