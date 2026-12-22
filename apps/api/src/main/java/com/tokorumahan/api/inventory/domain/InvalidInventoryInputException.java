package com.tokorumahan.api.inventory.domain;

import java.util.Map;

public class InvalidInventoryInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidInventoryInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
