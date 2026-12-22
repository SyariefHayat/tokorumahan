package com.tokorumahan.api.master;

import java.util.UUID;

/** Dilempar saat referensi unit usaha tidak ditemukan (AC-MST-005, CON-02). */
public class BusinessUnitNotFoundException extends RuntimeException {

    public BusinessUnitNotFoundException(UUID businessUnitId) {
        super("Unit usaha tidak ditemukan: " + businessUnitId);
    }
}
