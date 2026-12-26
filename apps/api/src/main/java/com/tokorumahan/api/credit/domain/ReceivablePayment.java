package com.tokorumahan.api.credit.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Hasil/riwayat pencatatan pembayaran piutang beserta rincian alokasi & pecahan per unit usaha. */
public record ReceivablePayment(
        long id,
        UUID clientUuid,
        String requestHash,
        UUID businessUnitId,
        long customerId,
        String customerName,
        long amount,
        Instant paidAt,
        long receivedBy,
        String note,
        List<AllocationDetail> allocations,
        List<UnitBreakdown> unitBreakdown,
        long remainingCustomerTotal) {

    public record AllocationDetail(long receivableId, UUID businessUnitId, long amount) {}

    public record UnitBreakdown(UUID businessUnitId, long amount) {}
}
