package com.tokorumahan.api.credit.domain;

public class ReceivableNotFoundException extends RuntimeException {

    public ReceivableNotFoundException(long receivableId) {
        super("Piutang bon tidak ditemukan: " + receivableId);
    }
}
