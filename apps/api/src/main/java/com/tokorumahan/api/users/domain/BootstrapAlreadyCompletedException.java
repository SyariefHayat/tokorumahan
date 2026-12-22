package com.tokorumahan.api.users.domain;

/** Dilempar saat operasi bootstrap dipanggil setelah akun Pemilik pertama sudah ada. */
public class BootstrapAlreadyCompletedException extends RuntimeException {

    public BootstrapAlreadyCompletedException() {
        super("Setup awal sudah selesai. Silakan masuk melalui halaman login.");
    }
}
