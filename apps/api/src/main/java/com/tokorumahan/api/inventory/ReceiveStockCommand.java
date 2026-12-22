package com.tokorumahan.api.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Perintah penerimaan barang ke Inventory (digunakan PUR atau pembukaan stok). */
public record ReceiveStockCommand(
        UUID businessUnitId,
        long productId,
        BigDecimal quantityBase,
        BigDecimal unitCost,
        long sellingPrice,
        String sourceType,
        Long sourceId,
        Instant receivedAt,
        long actorUserId,
        String note) {}
