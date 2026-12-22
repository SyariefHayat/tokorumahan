package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockMovement(
        Long id,
        UUID businessUnitId,
        long productId,
        Long batchId,
        String movementType,
        BigDecimal quantityChange,
        String sourceType,
        Long sourceId,
        Instant occurredAt,
        long createdBy,
        String note) {}
