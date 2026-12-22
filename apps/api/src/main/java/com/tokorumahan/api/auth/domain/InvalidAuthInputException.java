package com.tokorumahan.api.auth.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Dilempar saat masukan endpoint AUTH tidak memenuhi aturan validasi (HTTP 422). */
public class InvalidAuthInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidAuthInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
