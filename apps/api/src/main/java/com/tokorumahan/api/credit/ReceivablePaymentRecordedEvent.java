package com.tokorumahan.api.credit;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event yang diterbitkan per unit usaha asal bon setiap kali pembayaran piutang berhasil dicatat.
 * Dikonsumsi oleh modul FIN (#11) untuk membukukan penerimaan kas pelunasan bon secara terpisah dari penjualan
 * (AC-CRD-008, AC-CRD-011, CON-02, CON-06).
 */
public record ReceivablePaymentRecordedEvent(
        long paymentId,
        UUID clientUuid,
        UUID businessUnitId,
        long customerId,
        String customerName,
        long amount,
        Instant paidAt,
        long receivedBy,
        String note) {}
