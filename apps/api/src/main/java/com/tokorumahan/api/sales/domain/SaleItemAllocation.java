package com.tokorumahan.api.sales.domain;

import java.math.BigDecimal;

/** Snapshot alokasi batch persediaan untuk satu item penjualan (CON-05). */
public record SaleItemAllocation(
        Long id,
        long batchId,
        BigDecimal quantity,
        long unitPrice,
        long lineTotal,
        BigDecimal unitCost,
        boolean deficit) {}
