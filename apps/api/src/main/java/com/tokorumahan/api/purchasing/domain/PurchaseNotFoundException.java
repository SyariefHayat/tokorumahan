package com.tokorumahan.api.purchasing.domain;

public class PurchaseNotFoundException extends RuntimeException {
    public PurchaseNotFoundException(long purchaseId) {
        super("Data kulakan tidak ditemukan: " + purchaseId);
    }
}
