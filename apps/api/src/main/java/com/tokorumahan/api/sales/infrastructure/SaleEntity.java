package com.tokorumahan.api.sales.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sales")
public class SaleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_number", nullable = false, unique = true, length = 40)
    private String saleNumber;

    @Column(name = "client_uuid", nullable = false, unique = true)
    private UUID clientUuid;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "business_unit_id", nullable = false)
    private UUID businessUnitId;

    @Column(name = "cashier_id", nullable = false)
    private long cashierId;

    @Column(name = "cashier_name", nullable = false, length = 120)
    private String cashierName;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", length = 120)
    private String customerName;

    @Column(name = "sold_at", nullable = false)
    private Instant soldAt;

    @Column(name = "device_id", length = 120)
    private String deviceId;

    @Column(name = "total_amount", nullable = false)
    private long totalAmount;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "current_revision", nullable = false)
    private int currentRevision;

    @Column(name = "receivable_id")
    private Long receivableId;

    @Column(name = "stock_review_flagged", nullable = false)
    private boolean stockReviewFlagged;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SaleEntity() {}

    public SaleEntity(
            String saleNumber,
            UUID clientUuid,
            String requestHash,
            UUID businessUnitId,
            long cashierId,
            String cashierName,
            Long customerId,
            String customerName,
            Instant soldAt,
            String deviceId,
            String note,
            Instant now) {
        this.saleNumber = saleNumber;
        this.clientUuid = clientUuid;
        this.requestHash = requestHash;
        this.businessUnitId = businessUnitId;
        this.cashierId = cashierId;
        this.cashierName = cashierName;
        this.customerId = customerId;
        this.customerName = customerName;
        this.soldAt = soldAt;
        this.deviceId = deviceId;
        this.totalAmount = 0L;
        this.status = "completed";
        this.currentRevision = 1;
        this.stockReviewFlagged = false;
        this.note = note;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public String getSaleNumber() { return saleNumber; }
    public UUID getClientUuid() { return clientUuid; }
    public String getRequestHash() { return requestHash; }
    public UUID getBusinessUnitId() { return businessUnitId; }
    public long getCashierId() { return cashierId; }
    public String getCashierName() { return cashierName; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public Instant getSoldAt() { return soldAt; }
    public String getDeviceId() { return deviceId; }
    public long getTotalAmount() { return totalAmount; }
    public String getStatus() { return status; }
    public int getCurrentRevision() { return currentRevision; }
    public Long getReceivableId() { return receivableId; }
    public boolean isStockReviewFlagged() { return stockReviewFlagged; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void assignSaleNumber(String saleNumber) {
        this.saleNumber = saleNumber;
    }

    public void finalizeTotals(long totalAmount, boolean stockReviewFlagged, Instant now) {
        this.totalAmount = totalAmount;
        this.stockReviewFlagged = stockReviewFlagged;
        this.updatedAt = now;
    }

    public void markCancelled(Instant now) {
        this.status = "cancelled";
        this.updatedAt = now;
    }

    public void applyCorrection(
            int newRevision,
            long newTotalAmount,
            Long newCustomerId,
            String newCustomerName,
            boolean stockReviewFlagged,
            Instant now) {
        this.currentRevision = newRevision;
        this.totalAmount = newTotalAmount;
        this.customerId = newCustomerId;
        this.customerName = newCustomerName;
        this.stockReviewFlagged = stockReviewFlagged;
        this.updatedAt = now;
    }

    public void attachReceivableId(long receivableId, Instant now) {
        this.receivableId = receivableId;
        this.updatedAt = now;
    }
}
