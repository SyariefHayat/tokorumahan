package com.tokorumahan.api.products.domain;

import com.tokorumahan.api.products.ProductUnitDefinition;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Entitas domain produk katalog. Nilai uang disimpan sebagai long Rupiah utuh (CON-01). */
public final class Product {

    private final Long id;
    private final UUID businessUnitId;
    private final Long categoryId;
    private final String code;
    private final String barcode;
    private final String name;
    private final String baseUnit;
    private final BigDecimal minStock;
    private final long currentCostPrice;
    private final long currentSellingPrice;
    private final boolean active;
    private final List<ProductUnitDefinition> units;

    public Product(
            Long id,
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
        this.id = id;
        this.businessUnitId = Objects.requireNonNull(businessUnitId, "businessUnitId");
        this.categoryId = categoryId;
        this.code = code;
        this.barcode = barcode;
        this.name = Objects.requireNonNull(name, "name");
        this.baseUnit = Objects.requireNonNull(baseUnit, "baseUnit");
        this.minStock = minStock == null ? BigDecimal.ZERO : minStock;
        this.currentCostPrice = currentCostPrice;
        this.currentSellingPrice = currentSellingPrice;
        this.active = active;
        this.units = units == null ? List.of() : List.copyOf(units);
    }

    public Long id() {
        return id;
    }

    public UUID businessUnitId() {
        return businessUnitId;
    }

    public Long categoryId() {
        return categoryId;
    }

    public String code() {
        return code;
    }

    public String barcode() {
        return barcode;
    }

    public String name() {
        return name;
    }

    public String baseUnit() {
        return baseUnit;
    }

    public BigDecimal minStock() {
        return minStock;
    }

    public long currentCostPrice() {
        return currentCostPrice;
    }

    public long currentSellingPrice() {
        return currentSellingPrice;
    }

    public boolean active() {
        return active;
    }

    public List<ProductUnitDefinition> units() {
        return units;
    }

    public BigDecimal convertToBaseUnit(String unitName, BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProductInputException(
                    "Kuantitas konversi harus lebih besar dari 0.",
                    java.util.Map.of("quantity", "Kuantitas harus lebih besar dari 0."));
        }
        String normalizedUnit = unitName == null ? "" : unitName.trim();
        if (normalizedUnit.equalsIgnoreCase(baseUnit)) {
            return quantity.setScale(3, RoundingMode.HALF_UP);
        }
        return units.stream()
                .filter(u -> u.unitName().equalsIgnoreCase(normalizedUnit))
                .findFirst()
                .map(u -> quantity.multiply(u.factorToBase()).setScale(3, RoundingMode.HALF_UP))
                .orElseThrow(() -> new InvalidProductInputException(
                        "Satuan \"" + normalizedUnit + "\" tidak terdaftar pada produk ini.",
                        java.util.Map.of("unit_name", "Satuan tidak dikenal untuk produk ini.")));
    }
}
