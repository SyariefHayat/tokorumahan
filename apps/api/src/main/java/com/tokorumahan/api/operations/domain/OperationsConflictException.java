package com.tokorumahan.api.operations.domain;

public class OperationsConflictException extends RuntimeException {

    private final String errorCode;

    public OperationsConflictException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
