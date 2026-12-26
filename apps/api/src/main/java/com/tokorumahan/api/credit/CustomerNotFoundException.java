package com.tokorumahan.api.credit;

/** Exception publik modul Credit ketika pelanggan tidak ditemukan (404). */
public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(long customerId) {
        super("Pelanggan tidak ditemukan: " + customerId);
    }
}
