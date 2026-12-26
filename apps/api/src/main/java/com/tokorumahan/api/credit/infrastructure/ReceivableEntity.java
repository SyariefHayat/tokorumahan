package com.tokorumahan.api.credit.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "receivables")
public class ReceivableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "customer_id", nullable = false)
    private long customerId;

    @Column(name = "sale_id", nullable = false, unique = true)
    private long saleId;

    @Column(name = "sale_number", nullable = false, length = 40)
    private String saleNumber;

    @Column(name = "original_amount", nullable = false)
    private long originalAmount;

    @Column(name = "paid_amount", nullable = false)
    private long paidAmount;

    @Column(name = "remaining_amount", nullable = false)
    private long remainingAmount;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ReceivableEntity() {}

    public ReceivableEntity(
            UUID businessUnitId,
            long customerId,
            long saleId,
            String saleNumber,
            long originalAmount,
            Instant createdAt) {
        this.businessUnitId = businessUnitId;
        this.customerId = customerId;
        this.saleId = saleId;
        this.saleNumber = saleNumber;
        this.originalAmount = originalAmount;
        this.paidAmount = 0L;
        this.remainingAmount = originalAmount;
        this.status = "open";
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public long getCustomerId() { return customerId; }
    public long getSaleId() { return saleId; }
    public String getSaleNumber() { return saleNumber; }
    public long getOriginalAmount() { return originalAmount; }
    public long getPaidAmount() { return paidAmount; }
    public long getRemainingAmount() { return remainingAmount; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void applyPayment(long allocationAmount, Instant now) {
        this.paidAmount = Math.addExact(this.paidAmount, allocationAmount);
        this.remainingAmount = this.originalAmount - this.paidAmount;
        this.status = this.remainingAmount == 0L ? "paid" : "partial";
        this.updatedAt = now;
    }

    public void updateForSaleCorrection(long newOriginalAmount, long newCustomerId, Instant now) {
        this.customerId = newCustomerId;
        this.originalAmount = newOriginalAmount;
        this.remainingAmount = newOriginalAmount - this.paidAmount;
        this.status = this.remainingAmount == 0L
                ? "paid"
                : this.paidAmount > 0L ? "partial" : "open";
        this.updatedAt = now;
    }

    public void markCancelled(Instant now) {
        this.status = "cancelled";
        this.remainingAmount = 0L;
        this.updatedAt = now;
    }
}
