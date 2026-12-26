package com.tokorumahan.api.products.domain;

import java.time.Instant;

/** Catatan riwayat perubahan harga append-only (CON-04, AC-PRD-005). */
public record PriceHistoryEntry(
        Long id,
        long productId,
        Long oldCostPrice,
        long newCostPrice,
        Long oldSellingPrice,
        long newSellingPrice,
        long changedBy,
        Instant changedAt) {
}
