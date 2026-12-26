package com.tokorumahan.api.operations;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * API publik modul Operasional Harian (OPS) untuk dipakai lintas modul (RPT/SYNC)
 * tanpa mengakses tabel internal {@code daily_operations} secara langsung.
 */
public interface OperationsApi {

    /** Mengembalikan status operasional ({@code open}, {@code closed}, {@code non_operational}) bila ada. */
    Optional<String> findOperationStatus(UUID businessUnitId, LocalDate operationDate);

    /** Memeriksa apakah tanggal bisnis tertentu untuk satu unit usaha sudah berstatus {@code closed}. */
    boolean isDayClosed(UUID businessUnitId, LocalDate operationDate);
}
