package com.tokorumahan.api.credit.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Agregat domain piutang bon yang terikat pada satu transaksi penjualan dan unit usaha asal. */
public record Receivable(
        Long id,
        UUID businessUnitId,
        long customerId,
        String customerName,
        long saleId,
        String saleNumber,
        long originalAmount,
        long paidAmount,
        long remainingAmount,
        String status,
        Instant createdAt,
        List<PaymentEntry> payments) {

    public record PaymentEntry(long paymentId, long amount, Instant paidAt) {}
}
