package com.tokorumahan.api.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Perintah pembalikan stok untuk pembatalan penjualan sesuai batch alokasi asal. */
public record ReverseSaleAllocationCommand(
        UUID businessUnitId,
        long productId,
        long saleId,
        List<BatchQuantity> allocations,
        Instant occurredAt,
        long actorUserId,
        String note) {

    public record BatchQuantity(long batchId, BigDecimal quantity) {}
}
