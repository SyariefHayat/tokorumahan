package com.tokorumahan.api.finance.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "cash_transactions")
public class CashTransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "txn_type", nullable = false, length = 30)
    private String txnType;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "operation_date", nullable = false)
    private LocalDate operationDate;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "source_type", length = 40)
    private String sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "created_by", nullable = false)
    private long createdBy;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CashTransactionEntity() {}

    public CashTransactionEntity(
            UUID businessUnitId,
            String txnType,
            long amount,
            LocalDate operationDate,
            Instant occurredAt,
            String sourceType,
            Long sourceId,
            long createdBy,
            String note,
            Instant createdAt) {
        this.businessUnitId = businessUnitId;
        this.txnType = txnType;
        this.amount = amount;
        this.operationDate = operationDate;
        this.occurredAt = occurredAt;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.createdBy = createdBy;
        this.note = note;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public String getTxnType() { return txnType; }
    public long getAmount() { return amount; }
    public LocalDate getOperationDate() { return operationDate; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getSourceType() { return sourceType; }
    public Long getSourceId() { return sourceId; }
    public long getCreatedBy() { return createdBy; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
