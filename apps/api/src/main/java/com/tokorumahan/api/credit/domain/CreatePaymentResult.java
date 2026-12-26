package com.tokorumahan.api.credit.domain;

/** Hasil pencatatan pembayaran piutang — membedakan baru (201) dan replay idempoten (200). */
public record CreatePaymentResult(ReceivablePayment payment, boolean idempotentReplay) {}
