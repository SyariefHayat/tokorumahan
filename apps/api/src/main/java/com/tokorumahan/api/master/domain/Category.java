package com.tokorumahan.api.master.domain;

import java.util.Objects;
import java.util.UUID;

/** Entitas domain kategori produk yang terikat permanen pada satu unit usaha (CON-02). */
public final class Category {

    private final Long id;
    private final UUID businessUnitId;
    private final String name;
    private final boolean active;

    public Category(Long id, UUID businessUnitId, String name, boolean active) {
        this.id = id;
        this.businessUnitId = Objects.requireNonNull(businessUnitId, "businessUnitId");
        this.name = Objects.requireNonNull(name, "name");
        this.active = active;
    }

    public Long id() {
        return id;
    }

    public UUID businessUnitId() {
        return businessUnitId;
    }

    public String name() {
        return name;
    }

    public boolean active() {
        return active;
    }

    public boolean belongsTo(UUID targetBusinessUnitId) {
        return businessUnitId.equals(targetBusinessUnitId);
    }
}
