package com.tokorumahan.api.finance.domain;

import java.util.Map;

public class InvalidFinanceInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidFinanceInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
