package com.tokorumahan.api.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Perintah alokasi pengeluaran stok (penjualan / penyesuaian keluar / konflik offline sync). */
public record AllocateStockCommand(
        UUID businessUnitId,
        long productId,
        Long preferredBatchId,
        BigDecimal quantityBase,
        String movementType,
        String sourceType,
        Long sourceId,
        boolean allowDeficit,
        Instant occurredAt,
        long actorUserId,
        String note) {}
