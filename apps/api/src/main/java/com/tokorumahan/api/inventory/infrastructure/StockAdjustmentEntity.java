package com.tokorumahan.api.inventory.infrastructure;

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
@Table(name = "stock_adjustments")
public class StockAdjustmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "adjustment_type", nullable = false, length = 20)
    private String adjustmentType;

    @Column(name = "quantity_change", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityChange;

    @Column(name = "unit_cost", precision = 14, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "adjusted_by", nullable = false)
    private Long adjustedBy;

    @Column(name = "adjusted_at", nullable = false)
    private Instant adjustedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StockAdjustmentEntity() {}

    public StockAdjustmentEntity(
            UUID businessUnitId,
            Long productId,
            Long batchId,
            String adjustmentType,
            BigDecimal quantityChange,
            BigDecimal unitCost,
            String reason,
            Long adjustedBy,
            Instant adjustedAt,
            Instant createdAt) {
        this.businessUnitId = businessUnitId;
        this.productId = productId;
        this.batchId = batchId;
        this.adjustmentType = adjustmentType;
        this.quantityChange = quantityChange;
        this.unitCost = unitCost;
        this.reason = reason;
        this.adjustedBy = adjustedBy;
        this.adjustedAt = adjustedAt;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public Long getProductId() { return productId; }
    public Long getBatchId() { return batchId; }
    public String getAdjustmentType() { return adjustmentType; }
    public BigDecimal getQuantityChange() { return quantityChange; }
    public BigDecimal getUnitCost() { return unitCost; }
    public String getReason() { return reason; }
    public Long getAdjustedBy() { return adjustedBy; }
    public Instant getAdjustedAt() { return adjustedAt; }
}
