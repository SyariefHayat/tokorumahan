package com.tokorumahan.api.finance.domain;

import java.time.LocalDate;
import java.util.UUID;

/** Penarikan uang untuk kebutuhan rumah tangga (khusus Pemilik, terpisah dari beban usaha). */
public record OwnerWithdrawal(
        Long id,
        UUID clientUuid,
        String requestHash,
        UUID businessUnitId,
        long amount,
        LocalDate withdrawalDate,
        String note,
        long recordedBy) {}
