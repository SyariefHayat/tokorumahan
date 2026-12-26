package com.tokorumahan.api.operations.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "daily_operation_corrections")
public class DailyOperationCorrectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "daily_operation_id", nullable = false)
    private long dailyOperationId;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "before_state", nullable = false)
    private String beforeState;

    @Column(name = "after_state", nullable = false)
    private String afterState;

    @Column(name = "corrected_by", nullable = false)
    private long correctedBy;

    @Column(name = "corrected_at", nullable = false)
    private Instant correctedAt;

    protected DailyOperationCorrectionEntity() {}

    public DailyOperationCorrectionEntity(
            long dailyOperationId,
            String reason,
            String beforeState,
            String afterState,
            long correctedBy,
            Instant correctedAt) {
        this.dailyOperationId = dailyOperationId;
        this.reason = reason;
        this.beforeState = beforeState;
        this.afterState = afterState;
        this.correctedBy = correctedBy;
        this.correctedAt = correctedAt;
    }

    public Long getId() {
        return id;
    }

    public long getDailyOperationId() {
        return dailyOperationId;
    }

    public String getReason() {
        return reason;
    }

    public String getBeforeState() {
        return beforeState;
    }

    public String getAfterState() {
        return afterState;
    }

    public long getCorrectedBy() {
        return correctedBy;
    }

    public Instant getCorrectedAt() {
        return correctedAt;
    }
}
