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
@Table(name = "inventory_batches")
public class InventoryBatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "initial_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal initialQty;

    @Column(name = "remaining_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal remainingQty;

    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "selling_price", nullable = false)
    private Long sellingPrice;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "is_deficit", nullable = false)
    private boolean deficit;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InventoryBatchEntity() {}

    public InventoryBatchEntity(
            Long id,
            UUID businessUnitId,
            Long productId,
            Instant receivedAt,
            BigDecimal initialQty,
            BigDecimal remainingQty,
            BigDecimal unitCost,
            Long sellingPrice,
            String sourceType,
            Long sourceId,
            boolean deficit,
            Long createdBy,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.businessUnitId = businessUnitId;
        this.productId = productId;
        this.receivedAt = receivedAt;
        this.initialQty = initialQty;
        this.remainingQty = remainingQty;
        this.unitCost = unitCost;
        this.sellingPrice = sellingPrice;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.deficit = deficit;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public Long getProductId() { return productId; }
    public Instant getReceivedAt() { return receivedAt; }
    public BigDecimal getInitialQty() { return initialQty; }
    public BigDecimal getRemainingQty() { return remainingQty; }
    public BigDecimal getUnitCost() { return unitCost; }
    public Long getSellingPrice() { return sellingPrice; }
    public String getSourceType() { return sourceType; }
    public Long getSourceId() { return sourceId; }
    public boolean isDeficit() { return deficit; }
    public Long getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setRemainingQty(BigDecimal remainingQty) { this.remainingQty = remainingQty; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
