package com.tokorumahan.api.users;

import java.time.Instant;

/**
 * Snapshot kredensial dan status akun yang diekspos USR kepada AUTH
 * melalui batas modul publik. {@link #toString()} tidak mencetak {@code pinHash} (CON-11).
 */
public record UserAuthRecord(
        long id,
        String username,
        String fullName,
        String role,
        String pinHash,
        boolean active,
        int failedLoginCount,
        Instant lockedUntil) {

    @Override
    public String toString() {
        return "UserAuthRecord{id=" + id
                + ", username='" + username + '\''
                + ", fullName='" + fullName + '\''
                + ", role='" + role + '\''
                + ", active=" + active
                + ", failedLoginCount=" + failedLoginCount
                + ", lockedUntil=" + lockedUntil
                + '}';
    }
}
