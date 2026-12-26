package com.tokorumahan.api.sales.domain;

/** Exception ketika aktor tidak memiliki hak akses pada operasi penjualan (403). */
public class SalesForbiddenException extends RuntimeException {

    public SalesForbiddenException(String message) {
        super(message);
    }
}
