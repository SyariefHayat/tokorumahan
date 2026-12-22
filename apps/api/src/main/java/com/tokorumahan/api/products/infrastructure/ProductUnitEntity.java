package com.tokorumahan.api.products.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product_units")
public class ProductUnitEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "unit_name", nullable = false, length = 50)
    private String unitName;

    @Column(name = "factor_to_base", nullable = false, precision = 12, scale = 3)
    private BigDecimal factorToBase;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ProductUnitEntity() {
    }

    public ProductUnitEntity(Long productId, String unitName, BigDecimal factorToBase, Instant createdAt) {
        this.productId = productId;
        this.unitName = unitName;
        this.factorToBase = factorToBase;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getUnitName() {
        return unitName;
    }

    public BigDecimal getFactorToBase() {
        return factorToBase;
    }
}
