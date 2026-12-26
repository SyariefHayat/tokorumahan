package com.tokorumahan.api.finance.domain;

import java.time.LocalDate;
import java.util.UUID;

/** Pengeluaran operasional unit usaha (dapat dicatat Pemilik atau Kasir, Decision Log D-00). */
public record Expense(
        Long id,
        UUID clientUuid,
        String requestHash,
        UUID businessUnitId,
        long amount,
        LocalDate expenseDate,
        String description,
        long recordedBy) {}
