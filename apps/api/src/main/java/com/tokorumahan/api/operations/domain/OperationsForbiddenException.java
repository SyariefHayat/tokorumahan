package com.tokorumahan.api.operations.domain;

public class OperationsForbiddenException extends RuntimeException {

    public OperationsForbiddenException(String message) {
        super(message);
    }
}
