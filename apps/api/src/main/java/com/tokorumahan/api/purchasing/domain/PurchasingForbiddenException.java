package com.tokorumahan.api.purchasing.domain;

public class PurchasingForbiddenException extends RuntimeException {
    public PurchasingForbiddenException() {
        super("Fitur pembelian/kulakan hanya untuk Pemilik.");
    }
}
