package com.tokorumahan.api.master;

import java.util.List;
import java.util.UUID;

/**
 * API publik modul Master (MST) untuk referensi tiga unit usaha tetap
 * dan validasi keterikatan kategori per unit (AC-MST-001–005, CON-02).
 */
public interface MasterApi {

    /** Mengembalikan seluruh unit usaha tetap (SEMBAKO, GALON, LPG). */
    List<BusinessUnitSummary> listBusinessUnits();

    /** Memastikan unit usaha yang dirujuk ada dan valid (AC-MST-005). */
    BusinessUnitSummary requireBusinessUnit(UUID businessUnitId);

    /**
     * Memastikan kategori ada, berstatus aktif, dan terikat pada {@code businessUnitId} yang sama.
     * Menolak kategori dari unit lain atau kategori nonaktif (AC-MST-004, CON-02).
     */
    CategorySummary requireActiveCategoryInBusinessUnit(UUID businessUnitId, long categoryId);
}
