package com.tokorumahan.api.auth.domain;

/** Dilempar saat kredensial login/unlock tidak valid atau akun nonaktif tanpa membocorkan detail. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
