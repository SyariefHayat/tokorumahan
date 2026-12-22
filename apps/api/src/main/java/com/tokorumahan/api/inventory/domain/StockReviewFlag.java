package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockReviewFlag(
        Long id,
        UUID businessUnitId,
        long productId,
        Long saleId,
        BigDecimal stockAfter,
        String status,
        Instant detectedAt,
        String resolutionNote,
        Long resolvedBy,
        Instant resolvedAt) {}
