package com.tokorumahan.api.purchasing;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Domain event yang diterbitkan hanya ketika pembayaran kulakan benar-benar dibayar dari kas unit
 * ({@code paid_from_cash = true}), agar modul FIN membukukan kas keluar terpisah dari HPP
 * (AC-PUR-004, CON-06, Decision Log #9).
 */
public record StockPurchasePaidEvent(
        long purchaseId,
        UUID businessUnitId,
        long totalCost,
        LocalDate purchaseDate,
        long actorUserId,
        Instant occurredAt,
        String note) {}
