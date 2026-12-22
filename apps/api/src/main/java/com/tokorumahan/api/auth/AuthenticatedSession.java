package com.tokorumahan.api.auth;

/**
 * Konteks sesi terautentikasi yang diekspos modul AUTH ke seluruh modul domain
 * sebagai bukti aktor manusia (CON-10, CON-12).
 */
public record AuthenticatedSession(
        long sessionId,
        long userId,
        String username,
        String fullName,
        String role,
        boolean active,
        boolean locked) {

    public boolean isOwner() {
        return "owner".equals(role);
    }
}
