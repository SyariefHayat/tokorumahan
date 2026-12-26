package com.tokorumahan.api.master;

import java.util.UUID;

/** Ringkasan unit usaha yang diekspos modul MST ke modul lain. */
public record BusinessUnitSummary(UUID id, String code, String name, boolean active) {
}
