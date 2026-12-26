package com.tokorumahan.api.purchasing.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record StockPurchase(
        Long id,
        UUID businessUnitId,
        UUID clientUuid,
        LocalDate purchaseDate,
        long totalCost,
        boolean paidFromCash,
        String paymentStatus,
        String note,
        List<StockPurchaseItem> items,
        long createdBy) {}
