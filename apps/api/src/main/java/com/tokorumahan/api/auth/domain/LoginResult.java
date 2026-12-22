package com.tokorumahan.api.auth.domain;

/**
 * Hasil login berhasil. {@link #toString()} menyembunyikan token (CON-11).
 */
public record LoginResult(
        String token,
        int expiresInSeconds,
        int idleLockSeconds,
        long userId,
        String username,
        String fullName,
        String role,
        boolean active) {

    @Override
    public String toString() {
        return "LoginResult{token='[REDACTED]'"
                + ", expiresInSeconds=" + expiresInSeconds
                + ", idleLockSeconds=" + idleLockSeconds
                + ", userId=" + userId
                + ", username='" + username + '\''
                + ", role='" + role + '\''
                + '}';
    }
}
