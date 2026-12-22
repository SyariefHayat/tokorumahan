package com.tokorumahan.api.products.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false, updatable = false)
    private UUID businessUnitId;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "code", length = 50)
    private String code;

    @Column(name = "barcode", length = 64)
    private String barcode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "base_unit", nullable = false, length = 50)
    private String baseUnit;

    @Column(name = "min_stock", nullable = false, precision = 12, scale = 3)
    private BigDecimal minStock;

    @Column(name = "current_cost_price", nullable = false)
    private long currentCostPrice;

    @Column(name = "current_selling_price", nullable = false)
    private long currentSellingPrice;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_by", nullable = false, updatable = false)
    private Long createdBy;

    @Column(name = "updated_by", nullable = false)
    private Long updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProductEntity() {
    }

    public ProductEntity(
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
            long actorUserId,
            Instant now) {
        this.businessUnitId = businessUnitId;
        this.categoryId = categoryId;
        this.code = code;
        this.barcode = barcode;
        this.name = name;
        this.baseUnit = baseUnit;
        this.minStock = minStock;
        this.currentCostPrice = currentCostPrice;
        this.currentSellingPrice = currentSellingPrice;
        this.active = active;
        this.createdBy = actorUserId;
        this.updatedBy = actorUserId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public UUID getBusinessUnitId() {
        return businessUnitId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCode() {
        return code;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getName() {
        return name;
    }

    public String getBaseUnit() {
        return baseUnit;
    }

    public BigDecimal getMinStock() {
        return minStock;
    }

    public long getCurrentCostPrice() {
        return currentCostPrice;
    }

    public long getCurrentSellingPrice() {
        return currentSellingPrice;
    }

    public boolean isActive() {
        return active;
    }

    public void update(
            Long categoryId,
            String code,
            String barcode,
            String name,
            BigDecimal minStock,
            long currentCostPrice,
            long currentSellingPrice,
            boolean active,
            long actorUserId,
            Instant now) {
        this.categoryId = categoryId;
        this.code = code;
        this.barcode = barcode;
        this.name = name;
        this.minStock = minStock;
        this.currentCostPrice = currentCostPrice;
        this.currentSellingPrice = currentSellingPrice;
        this.active = active;
        this.updatedBy = actorUserId;
        this.updatedAt = now;
    }
}
