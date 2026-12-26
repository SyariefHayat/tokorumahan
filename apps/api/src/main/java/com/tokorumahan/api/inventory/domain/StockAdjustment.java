package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockAdjustment(
        Long id,
        UUID businessUnitId,
        long productId,
        Long batchId,
        String adjustmentType,
        BigDecimal quantityChange,
        BigDecimal unitCost,
        String reason,
        long adjustedBy,
        Instant adjustedAt) {}
