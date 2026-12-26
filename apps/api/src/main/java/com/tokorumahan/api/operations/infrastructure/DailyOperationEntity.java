package com.tokorumahan.api.operations.infrastructure;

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
@Table(name = "daily_operations")
public class DailyOperationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "operation_date", nullable = false)
    private LocalDate operationDate;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "opening_balance", nullable = false)
    private long openingBalance;

    @Column(name = "expected_cash")
    private Long expectedCash;

    @Column(name = "physical_cash")
    private Long physicalCash;

    @Column(name = "cash_difference")
    private Long cashDifference;

    @Column(name = "difference_reason")
    private String differenceReason;

    @Column(name = "note")
    private String note;

    @Column(name = "opened_by", nullable = false)
    private long openedBy;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "closed_by")
    private Long closedBy;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DailyOperationEntity() {}

    public DailyOperationEntity(
            UUID businessUnitId,
            LocalDate operationDate,
            String status,
            long openingBalance,
            String note,
            long openedBy,
            Instant openedAt,
            Long closedBy,
            Instant closedAt,
            Instant now) {
        this.businessUnitId = businessUnitId;
        this.operationDate = operationDate;
        this.status = status;
        this.openingBalance = openingBalance;
        this.note = note;
        this.openedBy = openedBy;
        this.openedAt = openedAt;
        this.closedBy = closedBy;
        this.closedAt = closedAt;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public UUID getBusinessUnitId() {
        return businessUnitId;
    }

    public LocalDate getOperationDate() {
        return operationDate;
    }

    public String getStatus() {
        return status;
    }

    public long getOpeningBalance() {
        return openingBalance;
    }

    public Long getExpectedCash() {
        return expectedCash;
    }

    public Long getPhysicalCash() {
        return physicalCash;
    }

    public Long getCashDifference() {
        return cashDifference;
    }

    public String getDifferenceReason() {
        return differenceReason;
    }

    public String getNote() {
        return note;
    }

    public long getOpenedBy() {
        return openedBy;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Long getClosedBy() {
        return closedBy;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void applyClosing(
            long expectedCash,
            long physicalCash,
            long cashDifference,
            String differenceReason,
            long closedBy,
            Instant closedAt) {
        this.status = "closed";
        this.expectedCash = expectedCash;
        this.physicalCash = physicalCash;
        this.cashDifference = cashDifference;
        this.differenceReason = differenceReason;
        this.closedBy = closedBy;
        this.closedAt = closedAt;
        this.updatedAt = closedAt;
    }

    public void applyCorrection(
            long newOpeningBalance,
            long newExpectedCash,
            long newPhysicalCash,
            long newCashDifference,
            String newDifferenceReason,
            Instant correctedAt) {
        this.openingBalance = newOpeningBalance;
        this.expectedCash = newExpectedCash;
        this.physicalCash = newPhysicalCash;
        this.cashDifference = newCashDifference;
        this.differenceReason = newDifferenceReason;
        this.updatedAt = correctedAt;
    }
}
