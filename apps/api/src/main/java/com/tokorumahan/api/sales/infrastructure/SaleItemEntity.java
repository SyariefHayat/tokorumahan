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
@Table(name = "sale_items")
public class SaleItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_id", nullable = false)
    private long saleId;

    @Column(name = "revision", nullable = false)
    private int revision;

    @Column(name = "is_current", nullable = false)
    private boolean current;

    @Column(name = "product_id", nullable = false)
    private long productId;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "subtotal", nullable = false)
    private long subtotal;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SaleItemEntity() {}

    public SaleItemEntity(
            long saleId,
            int revision,
            boolean current,
            long productId,
            String productName,
            BigDecimal quantity,
            long subtotal,
            Instant createdAt) {
        this.saleId = saleId;
        this.revision = revision;
        this.current = current;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.subtotal = subtotal;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public long getSaleId() { return saleId; }
    public int getRevision() { return revision; }
    public boolean isCurrent() { return current; }
    public long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getQuantity() { return quantity; }
    public long getSubtotal() { return subtotal; }
    public Instant getCreatedAt() { return createdAt; }

    public void markSuperseded() {
        this.current = false;
    }
}
