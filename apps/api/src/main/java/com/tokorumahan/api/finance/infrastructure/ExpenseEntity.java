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
@Table(name = "expenses")
public class ExpenseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_uuid", nullable = false, unique = true)
    private UUID clientUuid;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "recorded_by", nullable = false)
    private long recordedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ExpenseEntity() {}

    public ExpenseEntity(
            UUID clientUuid,
            String requestHash,
            UUID businessUnitId,
            long amount,
            LocalDate expenseDate,
            String description,
            long recordedBy,
            Instant createdAt) {
        this.clientUuid = clientUuid;
        this.requestHash = requestHash;
        this.businessUnitId = businessUnitId;
        this.amount = amount;
        this.expenseDate = expenseDate;
        this.description = description;
        this.recordedBy = recordedBy;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getClientUuid() { return clientUuid; }
    public String getRequestHash() { return requestHash; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public long getAmount() { return amount; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public String getDescription() { return description; }
    public long getRecordedBy() { return recordedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
