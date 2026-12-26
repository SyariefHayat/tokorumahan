package com.tokorumahan.api.operations.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi modul Operasional Harian (tanpa ketergantungan Spring/JPA). */
public interface OperationsRepository {

    Optional<DailyOperation> findById(long id);

    Optional<DailyOperation> findByUnitAndDate(UUID businessUnitId, LocalDate operationDate);

    OperationsPage<DailyOperation> search(
            UUID businessUnitId, LocalDate from, LocalDate to, int page, int perPage);

    DailyOperation create(DailyOperation operation, Instant now);

    DailyOperation saveClosing(
            long id,
            long expectedCash,
            long physicalCash,
            long cashDifference,
            String differenceReason,
            long closedBy,
            Instant closedAt);

    DailyOperation saveCorrection(
            long id,
            long newOpeningBalance,
            long newExpectedCash,
            long newPhysicalCash,
            long newCashDifference,
            String newDifferenceReason,
            String reason,
            String beforeState,
            String afterState,
            long correctedBy,
            Instant correctedAt);
}
