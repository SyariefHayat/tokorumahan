package com.tokorumahan.api.products.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class InvalidProductInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidProductInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
