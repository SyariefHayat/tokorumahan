package com.tokorumahan.api.credit.domain;

import java.util.Map;

public class InvalidCreditInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidCreditInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
