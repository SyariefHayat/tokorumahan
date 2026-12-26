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
@Table(name = "cash_transfers")
public class CashTransferEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_uuid", unique = true)
    private UUID clientUuid;

    @Column(name = "request_hash", length = 64)
    private String requestHash;

    @Column(name = "from_business_unit_id", nullable = false)
    private UUID fromBusinessUnitId;

    @Column(name = "to_business_unit_id", nullable = false)
    private UUID toBusinessUnitId;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "transfer_date", nullable = false)
    private LocalDate transferDate;

    @Column(name = "note")
    private String note;

    @Column(name = "recorded_by", nullable = false)
    private long recordedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CashTransferEntity() {}

    public CashTransferEntity(
            UUID clientUuid,
            String requestHash,
            UUID fromBusinessUnitId,
            UUID toBusinessUnitId,
            long amount,
            LocalDate transferDate,
            String note,
            long recordedBy,
            Instant createdAt) {
        this.clientUuid = clientUuid;
        this.requestHash = requestHash;
        this.fromBusinessUnitId = fromBusinessUnitId;
        this.toBusinessUnitId = toBusinessUnitId;
        this.amount = amount;
        this.transferDate = transferDate;
        this.note = note;
        this.recordedBy = recordedBy;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getClientUuid() { return clientUuid; }
    public String getRequestHash() { return requestHash; }
    public UUID getFromBusinessUnitId() { return fromBusinessUnitId; }
    public UUID getToBusinessUnitId() { return toBusinessUnitId; }
    public long getAmount() { return amount; }
    public LocalDate getTransferDate() { return transferDate; }
    public String getNote() { return note; }
    public long getRecordedBy() { return recordedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
