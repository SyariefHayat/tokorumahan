package com.tokorumahan.api.auth.domain;

/** Dilempar saat percobaan PIN salah mencapai batas 5 kali (HTTP 429, jeda 15 menit). */
public class TooManyLoginAttemptsException extends RuntimeException {

    private final long retryAfterSeconds;

    public TooManyLoginAttemptsException(long retryAfterSeconds) {
        super("Terlalu banyak percobaan PIN salah. Silakan coba lagi setelah jeda keamanan berakhir.");
        this.retryAfterSeconds = Math.max(1L, retryAfterSeconds);
    }

    public long retryAfterSeconds() {
        return retryAfterSeconds;
    }
}
