package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InventoryBatch(
        Long id,
        UUID businessUnitId,
        long productId,
        Instant receivedAt,
        BigDecimal initialQty,
        BigDecimal remainingQty,
        BigDecimal unitCost,
        long sellingPrice,
        String sourceType,
        Long sourceId,
        boolean deficit,
        long createdBy) {}
