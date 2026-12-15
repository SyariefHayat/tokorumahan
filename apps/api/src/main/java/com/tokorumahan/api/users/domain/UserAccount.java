package com.tokorumahan.api.users.domain;

import java.util.Objects;

/**
 * Representasi domain akun pengguna.
 * Tidak mencetak hash PIN pada {@link #toString()} (CON-11).
 */
public final class UserAccount {

    private final Long id;
    private final String username;
    private final String fullName;
    private final UserRole role;
    private final String pinHash;
    private final boolean active;

    private UserAccount(
            Long id,
            String username,
            String fullName,
            UserRole role,
            String pinHash,
            boolean active) {
        this.id = id;
        this.username = Objects.requireNonNull(username, "username");
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.role = Objects.requireNonNull(role, "role");
        this.pinHash = Objects.requireNonNull(pinHash, "pinHash");
        this.active = active;
    }

    /**
     * Membuat entitas domain akun Pemilik awal.
     * Role selalu ditetapkan sebagai {@link UserRole#OWNER} dan status aktif.
     */
    public static UserAccount createInitialOwner(String username, String fullName, String pinHash) {
        if (pinHash == null || pinHash.isBlank()) {
            throw new IllegalArgumentException("Hash PIN tidak boleh kosong");
        }
        return new UserAccount(null, username, fullName, UserRole.OWNER, pinHash, true);
    }

    public static UserAccount restore(
            Long id,
            String username,
            String fullName,
            UserRole role,
            String pinHash,
            boolean active) {
        return new UserAccount(id, username, fullName, role, pinHash, active);
    }

    public Long id() {
        return id;
    }

    public String username() {
        return username;
    }

    public String fullName() {
        return fullName;
    }

    public UserRole role() {
        return role;
    }

    public String pinHash() {
        return pinHash;
    }

    public boolean active() {
        return active;
    }

    @Override
    public String toString() {
        return "UserAccount{id=" + id
                + ", username='" + username + '\''
                + ", fullName='" + fullName + '\''
                + ", role=" + role
                + ", active=" + active
                + '}';
    }
}
