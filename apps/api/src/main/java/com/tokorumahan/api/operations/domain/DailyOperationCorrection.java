package com.tokorumahan.api.operations.domain;

import java.time.Instant;

/** Catatan koreksi append-only untuk hari operasional yang sudah ditutup (CON-04, OPS-011). */
public record DailyOperationCorrection(
        Long id,
        long dailyOperationId,
        String reason,
        String beforeState,
        String afterState,
        long correctedBy,
        Instant correctedAt) {}
