package com.tokorumahan.api.finance.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entri ledger kas append-only per unit usaha (CON-01, CON-02, CON-04). */
public record CashTransaction(
        Long id,
        UUID businessUnitId,
        String txnType,
        long amount,
        LocalDate operationDate,
        Instant occurredAt,
        String sourceType,
        Long sourceId,
        long createdBy,
        String note) {}
