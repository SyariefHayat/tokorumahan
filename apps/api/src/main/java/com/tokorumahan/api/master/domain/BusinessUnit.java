package com.tokorumahan.api.master.domain;

import java.util.Objects;
import java.util.UUID;

/** Entitas domain unit usaha tetap (SEMBAKO, GALON, LPG). */
public final class BusinessUnit {

    private final UUID id;
    private final String code;
    private final String name;
    private final boolean active;

    public BusinessUnit(UUID id, String code, String name, boolean active) {
        this.id = Objects.requireNonNull(id, "id");
        this.code = Objects.requireNonNull(code, "code");
        this.name = Objects.requireNonNull(name, "name");
        this.active = active;
    }

    public UUID id() {
        return id;
    }

    public String code() {
        return code;
    }

    public String name() {
        return name;
    }

    public boolean active() {
        return active;
    }
}
