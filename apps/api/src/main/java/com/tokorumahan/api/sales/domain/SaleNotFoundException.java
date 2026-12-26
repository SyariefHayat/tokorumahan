package com.tokorumahan.api.sales.domain;

/** Exception ketika transaksi penjualan tidak ditemukan (404). */
public class SaleNotFoundException extends RuntimeException {

    public SaleNotFoundException(long saleId) {
        super("Transaksi penjualan tidak ditemukan: " + saleId);
    }
}
