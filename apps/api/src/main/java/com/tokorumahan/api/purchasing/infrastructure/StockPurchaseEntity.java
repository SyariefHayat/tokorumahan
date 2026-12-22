package com.tokorumahan.api.purchasing.infrastructure;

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
@Table(name = "stock_purchases")
public class StockPurchaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "client_uuid", unique = true)
    private UUID clientUuid;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(name = "total_cost", nullable = false)
    private Long totalCost;

    @Column(name = "paid_from_cash", nullable = false)
    private boolean paidFromCash;

    @Column(name = "payment_status", nullable = false, length = 20)
    private String paymentStatus;

    @Column(name = "note")
    private String note;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StockPurchaseEntity() {}

    public StockPurchaseEntity(
            UUID businessUnitId,
            UUID clientUuid,
            LocalDate purchaseDate,
            Long totalCost,
            boolean paidFromCash,
            String paymentStatus,
            String note,
            Long createdBy,
            Instant createdAt) {
        this.businessUnitId = businessUnitId;
        this.clientUuid = clientUuid;
        this.purchaseDate = purchaseDate;
        this.totalCost = totalCost;
        this.paidFromCash = paidFromCash;
        this.paymentStatus = paymentStatus;
        this.note = note;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public UUID getClientUuid() { return clientUuid; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public Long getTotalCost() { return totalCost; }
    public boolean isPaidFromCash() { return paidFromCash; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getNote() { return note; }
    public Long getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
