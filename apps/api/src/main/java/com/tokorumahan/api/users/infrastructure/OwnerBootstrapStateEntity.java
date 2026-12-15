package com.tokorumahan.api.users.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Penanda singleton (id = 1) selesainya bootstrap akun Pemilik pertama.
 * Constraint PRIMARY KEY dan CHECK (id = 1) di database menjamin atomisitas saat konkurensi (CON-03).
 */
@Entity
@Table(name = "owner_bootstrap_state")
public class OwnerBootstrapStateEntity {

    public static final short SINGLETON_ID = 1;

    @Id
    @Column(name = "id", nullable = false)
    private Short id;

    @Column(name = "owner_user_id", nullable = false, unique = true)
    private Long ownerUserId;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected OwnerBootstrapStateEntity() {
    }

    public OwnerBootstrapStateEntity(Long ownerUserId, Instant completedAt) {
        this.id = SINGLETON_ID;
        this.ownerUserId = ownerUserId;
        this.completedAt = completedAt;
    }

    public Short getId() {
        return id;
    }

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
