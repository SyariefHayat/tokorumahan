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
@Table(name = "receivable_payment_allocations")
public class ReceivablePaymentAllocationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false)
    private long paymentId;

    @Column(name = "receivable_id", nullable = false)
    private long receivableId;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ReceivablePaymentAllocationEntity() {}

    public ReceivablePaymentAllocationEntity(
            long paymentId,
            long receivableId,
            UUID businessUnitId,
            long amount,
            Instant createdAt) {
        this.paymentId = paymentId;
        this.receivableId = receivableId;
        this.businessUnitId = businessUnitId;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public long getPaymentId() { return paymentId; }
    public long getReceivableId() { return receivableId; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public long getAmount() { return amount; }
    public Instant getCreatedAt() { return createdAt; }
}
