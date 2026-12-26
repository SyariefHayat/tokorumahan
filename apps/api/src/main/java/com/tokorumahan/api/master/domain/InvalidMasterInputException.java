package com.tokorumahan.api.master.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class InvalidMasterInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidMasterInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
