package com.tokorumahan.api.master;

import java.util.UUID;

/** Ringkasan kategori yang diekspos modul MST ke modul lain (mis. PRD, SAL). */
public record CategorySummary(long id, UUID businessUnitId, String name, boolean active) {
}
