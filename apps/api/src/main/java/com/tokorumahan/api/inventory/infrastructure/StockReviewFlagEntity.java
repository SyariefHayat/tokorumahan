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
@Table(name = "stock_review_flags")
public class StockReviewFlagEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "sale_id")
    private Long saleId;

    @Column(name = "stock_after", nullable = false, precision = 12, scale = 3)
    private BigDecimal stockAfter;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;

    @Column(name = "resolution_note")
    private String resolutionNote;

    @Column(name = "resolved_by")
    private Long resolvedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StockReviewFlagEntity() {}

    public StockReviewFlagEntity(
            Long id,
            UUID businessUnitId,
            Long productId,
            Long saleId,
            BigDecimal stockAfter,
            String status,
            Instant detectedAt,
            String resolutionNote,
            Long resolvedBy,
            Instant resolvedAt,
            Instant createdAt) {
        this.id = id;
        this.businessUnitId = businessUnitId;
        this.productId = productId;
        this.saleId = saleId;
        this.stockAfter = stockAfter;
        this.status = status;
        this.detectedAt = detectedAt;
        this.resolutionNote = resolutionNote;
        this.resolvedBy = resolvedBy;
        this.resolvedAt = resolvedAt;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public Long getProductId() { return productId; }
    public Long getSaleId() { return saleId; }
    public BigDecimal getStockAfter() { return stockAfter; }
    public String getStatus() { return status; }
    public Instant getDetectedAt() { return detectedAt; }
    public String getResolutionNote() { return resolutionNote; }
    public Long getResolvedBy() { return resolvedBy; }
    public Instant getResolvedAt() { return resolvedAt; }

    public void setStatus(String status) { this.status = status; }
    public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }
    public void setResolvedBy(Long resolvedBy) { this.resolvedBy = resolvedBy; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
