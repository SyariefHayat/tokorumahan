package com.tokorumahan.api.finance.domain;

import java.time.LocalDate;
import java.util.UUID;

/** Transfer kas internal antarunit usaha (khusus Pemilik, bukan pendapatan/beban). */
public record CashTransfer(
        Long id,
        UUID clientUuid,
        String requestHash,
        UUID fromBusinessUnitId,
        UUID toBusinessUnitId,
        long amount,
        LocalDate transferDate,
        String note,
        long recordedBy) {}
