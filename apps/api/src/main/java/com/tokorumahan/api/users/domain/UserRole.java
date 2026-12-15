package com.tokorumahan.api.users.domain;

/** Peran pengguna sistem sesuai matriks otorisasi USR. */
public enum UserRole {
    OWNER("owner"),
    CASHIER("cashier");

    private final String value;

    UserRole(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static UserRole fromValue(String value) {
        for (UserRole role : values()) {
            if (role.value.equals(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Peran pengguna tidak dikenal: " + value);
    }
}
