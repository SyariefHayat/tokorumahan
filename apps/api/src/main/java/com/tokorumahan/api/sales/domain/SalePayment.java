package com.tokorumahan.api.sales.domain;

/** Rincian pembayaran tunai/bon/campuran untuk transaksi penjualan (CON-01, SAL-009..011). */
public record SalePayment(
        long cashAmount,
        long cashReceived,
        long changeAmount,
        long bonAmount,
        Long customerId) {}
