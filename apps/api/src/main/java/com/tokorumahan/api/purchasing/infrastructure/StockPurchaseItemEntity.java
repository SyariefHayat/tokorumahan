package com.tokorumahan.api.purchasing.infrastructure;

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
@Table(name = "stock_purchase_items")
public class StockPurchaseItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "quantity_purchased", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityPurchased;

    @Column(name = "unit_name", nullable = false, length = 50)
    private String unitName;

    @Column(name = "factor_to_base", nullable = false, precision = 12, scale = 3)
    private BigDecimal factorToBase;

    @Column(name = "quantity_base", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityBase;

    @Column(name = "line_cost", nullable = false)
    private Long lineCost;

    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "selling_price", nullable = false)
    private Long sellingPrice;

    @Column(name = "inventory_batch_id")
    private Long inventoryBatchId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StockPurchaseItemEntity() {}

    public StockPurchaseItemEntity(
            Long purchaseId,
            UUID businessUnitId,
            Long productId,
            String productName,
            BigDecimal quantityPurchased,
            String unitName,
            BigDecimal factorToBase,
            BigDecimal quantityBase,
            Long lineCost,
            BigDecimal unitCost,
            Long sellingPrice,
            Long inventoryBatchId,
            Instant createdAt) {
        this.purchaseId = purchaseId;
        this.businessUnitId = businessUnitId;
        this.productId = productId;
        this.productName = productName;
        this.quantityPurchased = quantityPurchased;
        this.unitName = unitName;
        this.factorToBase = factorToBase;
        this.quantityBase = quantityBase;
        this.lineCost = lineCost;
        this.unitCost = unitCost;
        this.sellingPrice = sellingPrice;
        this.inventoryBatchId = inventoryBatchId;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getPurchaseId() { return purchaseId; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getQuantityPurchased() { return quantityPurchased; }
    public String getUnitName() { return unitName; }
    public BigDecimal getFactorToBase() { return factorToBase; }
    public BigDecimal getQuantityBase() { return quantityBase; }
    public Long getLineCost() { return lineCost; }
    public BigDecimal getUnitCost() { return unitCost; }
    public Long getSellingPrice() { return sellingPrice; }
    public Long getInventoryBatchId() { return inventoryBatchId; }
}
