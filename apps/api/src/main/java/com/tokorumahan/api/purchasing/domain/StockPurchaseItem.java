package com.tokorumahan.api.purchasing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record StockPurchaseItem(
        Long id,
        Long purchaseId,
        UUID businessUnitId,
        long productId,
        String productName,
        BigDecimal quantityPurchased,
        String unitName,
        BigDecimal factorToBase,
        BigDecimal quantityBase,
        long lineCost,
        BigDecimal unitCost,
        long sellingPrice,
        Long batchId,
        LocalDate purchaseDate) {}
