package com.tokorumahan.api.purchasing;

import java.time.LocalDate;
import java.util.UUID;

/** API publik modul Purchasing (PUR) untuk kebutuhan laporan & referensi lintas modul. */
public interface PurchasingApi {

    /** Menghitung total nilai kulakan pada unit usaha dan rentang tanggal tertentu (Rupiah utuh). */
    long sumTotalPurchaseCost(UUID businessUnitId, LocalDate from, LocalDate to);
}
