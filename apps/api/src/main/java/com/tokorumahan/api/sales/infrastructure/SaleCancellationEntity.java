package com.tokorumahan.api.sales.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "sale_cancellations")
public class SaleCancellationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_id", nullable = false, unique = true)
    private long saleId;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "cancelled_by", nullable = false)
    private long cancelledBy;

    @Column(name = "cancelled_at", nullable = false)
    private Instant cancelledAt;

    protected SaleCancellationEntity() {}

    public SaleCancellationEntity(long saleId, String reason, long cancelledBy, Instant cancelledAt) {
        this.saleId = saleId;
        this.reason = reason;
        this.cancelledBy = cancelledBy;
        this.cancelledAt = cancelledAt;
    }

    public Long getId() { return id; }
    public long getSaleId() { return saleId; }
    public String getReason() { return reason; }
    public long getCancelledBy() { return cancelledBy; }
    public Instant getCancelledAt() { return cancelledAt; }
}
