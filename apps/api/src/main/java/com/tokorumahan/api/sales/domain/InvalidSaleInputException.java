package com.tokorumahan.api.sales.domain;

import java.util.Map;

/** Exception ketika payload transaksi penjualan melanggar aturan validasi (422). */
public class InvalidSaleInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidSaleInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
