package com.tokorumahan.api.credit;

/**
 * Exception konflik bisnis publik modul Credit (409):
 * {@code OVER_PAYMENT}, {@code IDEMPOTENCY_CONFLICT}, {@code RECEIVABLE_CONFLICT}.
 */
public class CreditConflictException extends RuntimeException {

    private final String errorCode;

    public CreditConflictException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
