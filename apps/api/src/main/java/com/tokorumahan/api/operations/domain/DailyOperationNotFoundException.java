package com.tokorumahan.api.operations.domain;

public class DailyOperationNotFoundException extends RuntimeException {

    public DailyOperationNotFoundException(long id) {
        super("Data operasional harian #" + id + " tidak ditemukan.");
    }
}
