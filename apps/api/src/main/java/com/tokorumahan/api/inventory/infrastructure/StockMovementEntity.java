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
@Table(name = "stock_movements")
public class StockMovementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "movement_type", nullable = false, length = 30)
    private String movementType;

    @Column(name = "quantity_change", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityChange;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StockMovementEntity() {}

    public StockMovementEntity(
            UUID businessUnitId,
            Long productId,
            Long batchId,
            String movementType,
            BigDecimal quantityChange,
            String sourceType,
            Long sourceId,
            Instant occurredAt,
            Long createdBy,
            String note,
            Instant createdAt) {
        this.businessUnitId = businessUnitId;
        this.productId = productId;
        this.batchId = batchId;
        this.movementType = movementType;
        this.quantityChange = quantityChange;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.occurredAt = occurredAt;
        this.createdBy = createdBy;
        this.note = note;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public Long getProductId() { return productId; }
    public Long getBatchId() { return batchId; }
    public String getMovementType() { return movementType; }
    public BigDecimal getQuantityChange() { return quantityChange; }
    public String getSourceType() { return sourceType; }
    public Long getSourceId() { return sourceId; }
    public Instant getOccurredAt() { return occurredAt; }
    public Long getCreatedBy() { return createdBy; }
    public String getNote() { return note; }
}
