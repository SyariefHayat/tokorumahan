package com.tokorumahan.api.auth.domain;

/** Dilempar saat sesi terkunci karena tidak aktif selama 5 menit (HTTP 423). */
public class SessionLockedException extends RuntimeException {

    public SessionLockedException() {
        super("Sesi terkunci. Masukkan PIN untuk melanjutkan.");
    }
}
