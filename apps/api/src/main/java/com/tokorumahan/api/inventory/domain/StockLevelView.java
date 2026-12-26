package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record StockLevelView(
        long productId,
        UUID businessUnitId,
        String name,
        String baseUnit,
        BigDecimal minStock,
        BigDecimal stockQty,
        StockStatus stockStatus) {}
