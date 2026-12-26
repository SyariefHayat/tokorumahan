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
@Table(name = "shopping_list_items")
public class ShoppingListItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "planned_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal plannedQty;

    @Column(name = "unit_label", length = 50)
    private String unitLabel;

    @Column(name = "note")
    private String note;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_by", nullable = false)
    private Long updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ShoppingListItemEntity() {}

    public ShoppingListItemEntity(
            UUID businessUnitId,
            Long productId,
            BigDecimal plannedQty,
            String unitLabel,
            String note,
            String status,
            Long createdBy,
            Instant createdAt,
            Long updatedBy,
            Instant updatedAt) {
        this.businessUnitId = businessUnitId;
        this.productId = productId;
        this.plannedQty = plannedQty;
        this.unitLabel = unitLabel;
        this.note = note;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public Long getProductId() { return productId; }
    public BigDecimal getPlannedQty() { return plannedQty; }
    public String getUnitLabel() { return unitLabel; }
    public String getNote() { return note; }
    public String getStatus() { return status; }

    public void setPlannedQty(BigDecimal plannedQty) { this.plannedQty = plannedQty; }
    public void setUnitLabel(String unitLabel) { this.unitLabel = unitLabel; }
    public void setNote(String note) { this.note = note; }
    public void setStatus(String status) { this.status = status; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
