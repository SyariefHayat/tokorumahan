package com.tokorumahan.api.operations.domain;

import java.util.Map;

public class InvalidOperationsInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidOperationsInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
