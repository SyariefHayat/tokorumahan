package com.tokorumahan.api.products.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Entitas append-only untuk {@code product_price_history} (CON-04). */
@Entity
@Table(name = "product_price_history")
public class ProductPriceHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false, updatable = false)
    private Long productId;

    @Column(name = "old_cost_price", updatable = false)
    private Long oldCostPrice;

    @Column(name = "new_cost_price", nullable = false, updatable = false)
    private long newCostPrice;

    @Column(name = "old_selling_price", updatable = false)
    private Long oldSellingPrice;

    @Column(name = "new_selling_price", nullable = false, updatable = false)
    private long newSellingPrice;

    @Column(name = "changed_by", nullable = false, updatable = false)
    private Long changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    protected ProductPriceHistoryEntity() {
    }

    public ProductPriceHistoryEntity(
            Long productId,
            Long oldCostPrice,
            long newCostPrice,
            Long oldSellingPrice,
            long newSellingPrice,
            Long changedBy,
            Instant changedAt) {
        this.productId = productId;
        this.oldCostPrice = oldCostPrice;
        this.newCostPrice = newCostPrice;
        this.oldSellingPrice = oldSellingPrice;
        this.newSellingPrice = newSellingPrice;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getOldCostPrice() {
        return oldCostPrice;
    }

    public long getNewCostPrice() {
        return newCostPrice;
    }

    public Long getOldSellingPrice() {
        return oldSellingPrice;
    }

    public long getNewSellingPrice() {
        return newSellingPrice;
    }

    public Long getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
