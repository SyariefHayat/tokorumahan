package com.tokorumahan.api.users.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "role", nullable = false, length = 20)
    private String role;

    @Column(name = "pin_hash", nullable = false, columnDefinition = "TEXT")
    private String pinHash;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "failed_login_count", nullable = false)
    private int failedLoginCount;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserEntity() {
    }

    public UserEntity(
            String username,
            String fullName,
            String role,
            String pinHash,
            boolean active,
            Instant now) {
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.pinHash = pinHash;
        this.active = active;
        this.failedLoginCount = 0;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public String getPinHash() {
        return pinHash;
    }

    public boolean isActive() {
        return active;
    }

    public int getFailedLoginCount() {
        return failedLoginCount;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void recordFailedLogin(Instant now, int maxFailures, java.time.Duration lockDuration) {
        if (this.lockedUntil != null && !this.lockedUntil.isAfter(now)) {
            this.failedLoginCount = 0;
            this.lockedUntil = null;
        }
        this.failedLoginCount += 1;
        if (this.failedLoginCount >= maxFailures) {
            this.lockedUntil = now.plus(lockDuration);
        }
        this.updatedAt = now;
    }

    public void resetLoginFailures(Instant now) {
        this.failedLoginCount = 0;
        this.lockedUntil = null;
        this.updatedAt = now;
    }
}
