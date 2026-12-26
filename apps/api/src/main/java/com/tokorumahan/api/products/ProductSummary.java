package com.tokorumahan.api.products;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Ringkasan produk yang diekspos modul PRD kepada modul lain (PUR, INV, SAL). */
public record ProductSummary(
        long id,
        UUID businessUnitId,
        Long categoryId,
        String code,
        String barcode,
        String name,
        String baseUnit,
        BigDecimal minStock,
        long currentCostPrice,
        long currentSellingPrice,
        boolean active,
        List<ProductUnitDefinition> units) {
}
