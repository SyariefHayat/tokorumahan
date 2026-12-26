package com.tokorumahan.api.finance.domain;

public class FinanceConflictException extends RuntimeException {

    private final String errorCode;

    public FinanceConflictException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
