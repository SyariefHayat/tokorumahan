package com.tokorumahan.api.sales.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "sale_payments")
public class SalePaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_id", nullable = false, unique = true)
    private long saleId;

    @Column(name = "cash_amount", nullable = false)
    private long cashAmount;

    @Column(name = "cash_received", nullable = false)
    private long cashReceived;

    @Column(name = "change_amount", nullable = false)
    private long changeAmount;

    @Column(name = "bon_amount", nullable = false)
    private long bonAmount;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SalePaymentEntity() {}

    public SalePaymentEntity(
            long saleId,
            long cashAmount,
            long cashReceived,
            long changeAmount,
            long bonAmount,
            Long customerId,
            Instant now) {
        this.saleId = saleId;
        this.cashAmount = cashAmount;
        this.cashReceived = cashReceived;
        this.changeAmount = changeAmount;
        this.bonAmount = bonAmount;
        this.customerId = customerId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public long getSaleId() { return saleId; }
    public long getCashAmount() { return cashAmount; }
    public long getCashReceived() { return cashReceived; }
    public long getChangeAmount() { return changeAmount; }
    public long getBonAmount() { return bonAmount; }
    public Long getCustomerId() { return customerId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updatePayment(
            long cashAmount,
            long cashReceived,
            long changeAmount,
            long bonAmount,
            Long customerId,
            Instant now) {
        this.cashAmount = cashAmount;
        this.cashReceived = cashReceived;
        this.changeAmount = changeAmount;
        this.bonAmount = bonAmount;
        this.customerId = customerId;
        this.updatedAt = now;
    }
}
