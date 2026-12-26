package com.tokorumahan.api.sales.domain;

/**
 * Exception konflik bisnis penjualan (409):
 * mis. {@code IDEMPOTENCY_CONFLICT}, {@code CANNOT_CANCEL}, {@code CANNOT_CORRECT}.
 */
public class SaleConflictException extends RuntimeException {

    private final String errorCode;

    public SaleConflictException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
