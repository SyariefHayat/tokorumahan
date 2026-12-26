package com.tokorumahan.api.credit.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "customers")
public class CustomerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "address")
    private String address;

    @Column(name = "note")
    private String note;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_by", nullable = false)
    private long createdBy;

    @Column(name = "updated_by", nullable = false)
    private long updatedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerEntity() {}

    public CustomerEntity(
            String name, String phone, String address, String note, long actorUserId, Instant now) {
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.note = note;
        this.active = true;
        this.createdBy = actorUserId;
        this.updatedBy = actorUserId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getNote() { return note; }
    public boolean isActive() { return active; }
    public long getCreatedBy() { return createdBy; }
    public long getUpdatedBy() { return updatedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(
            String name,
            String phone,
            String address,
            String note,
            Boolean active,
            long actorUserId,
            Instant now) {
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.note = note;
        if (active != null) {
            this.active = active;
        }
        this.updatedBy = actorUserId;
        this.updatedAt = now;
    }
}
