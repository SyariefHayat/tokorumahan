package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record ShoppingListItem(
        Long id,
        UUID businessUnitId,
        long productId,
        String productName,
        BigDecimal plannedQty,
        String unitLabel,
        String note,
        String status) {}
