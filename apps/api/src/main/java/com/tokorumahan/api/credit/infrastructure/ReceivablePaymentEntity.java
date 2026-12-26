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
@Table(name = "receivable_payments")
public class ReceivablePaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_uuid", nullable = false)
    private UUID clientUuid;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "customer_id", nullable = false)
    private long customerId;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "paid_at", nullable = false)
    private Instant paidAt;

    @Column(name = "received_by", nullable = false)
    private long receivedBy;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ReceivablePaymentEntity() {}

    public ReceivablePaymentEntity(
            UUID clientUuid,
            String requestHash,
            UUID businessUnitId,
            long customerId,
            long amount,
            Instant paidAt,
            long receivedBy,
            String note,
            Instant createdAt) {
        this.clientUuid = clientUuid;
        this.requestHash = requestHash;
        this.businessUnitId = businessUnitId;
        this.customerId = customerId;
        this.amount = amount;
        this.paidAt = paidAt;
        this.receivedBy = receivedBy;
        this.note = note;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getClientUuid() { return clientUuid; }
    public String getRequestHash() { return requestHash; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public long getCustomerId() { return customerId; }
    public long getAmount() { return amount; }
    public Instant getPaidAt() { return paidAt; }
    public long getReceivedBy() { return receivedBy; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
