package com.tokorumahan.api.operations.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Entitas domain operasional harian untuk satu unit usaha pada satu tanggal bisnis WIB (OPS-001..012). */
public record DailyOperation(
        Long id,
        UUID businessUnitId,
        LocalDate operationDate,
        String status,
        long openingBalance,
        Long expectedCash,
        Long physicalCash,
        Long cashDifference,
        String differenceReason,
        String note,
        long openedBy,
        Instant openedAt,
        Long closedBy,
        Instant closedAt,
        List<DailyOperationCorrection> corrections) {}
