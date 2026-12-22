package com.tokorumahan.api.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Ringkasan batch persediaan lintas modul. */
public record InventoryBatchSummary(
        long id,
        UUID businessUnitId,
        long productId,
        Instant receivedAt,
        BigDecimal initialQty,
        BigDecimal remainingQty,
        BigDecimal unitCost,
        long sellingPrice,
        String sourceType,
        boolean deficit) {}
