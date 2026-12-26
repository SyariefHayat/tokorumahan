package com.tokorumahan.api.sales.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sale_item_allocations")
public class SaleItemAllocationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_item_id", nullable = false)
    private long saleItemId;

    @Column(name = "batch_id", nullable = false)
    private long batchId;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_price", nullable = false)
    private long unitPrice;

    @Column(name = "line_total", nullable = false)
    private long lineTotal;

    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "is_deficit", nullable = false)
    private boolean deficit;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SaleItemAllocationEntity() {}

    public SaleItemAllocationEntity(
            long saleItemId,
            long batchId,
            BigDecimal quantity,
            long unitPrice,
            long lineTotal,
            BigDecimal unitCost,
            boolean deficit,
            Instant createdAt) {
        this.saleItemId = saleItemId;
        this.batchId = batchId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
        this.unitCost = unitCost;
        this.deficit = deficit;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public long getSaleItemId() { return saleItemId; }
    public long getBatchId() { return batchId; }
    public BigDecimal getQuantity() { return quantity; }
    public long getUnitPrice() { return unitPrice; }
    public long getLineTotal() { return lineTotal; }
    public BigDecimal getUnitCost() { return unitCost; }
    public boolean isDeficit() { return deficit; }
    public Instant getCreatedAt() { return createdAt; }
}
