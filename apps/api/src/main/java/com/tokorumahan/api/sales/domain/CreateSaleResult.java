package com.tokorumahan.api.sales.domain;

/** Hasil pembuatan penjualan — membedakan transaksi baru (201) dan replay idempoten (200). */
public record CreateSaleResult(Sale sale, boolean idempotentReplay) {}
