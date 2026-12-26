package com.tokorumahan.api.finance;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Domain event yang diterbitkan saat pengeluaran operasional baru dicatat oleh Pemilik atau Kasir,
 * agar modul NTF menyampaikan notifikasi dalam aplikasi ke Pemilik (REQ-F-FIN-014, Decision Log #7).
 */
public record ExpenseRecordedEvent(
        long expenseId,
        UUID businessUnitId,
        long amount,
        LocalDate expenseDate,
        String description,
        long recordedBy,
        Instant occurredAt) {}
