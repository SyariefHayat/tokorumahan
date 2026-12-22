package com.tokorumahan.api.purchasing.domain;

import java.util.Map;

public class InvalidPurchaseInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidPurchaseInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
