package com.tokorumahan.api.users.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Dilempar saat masukan bootstrap akun Pemilik pertama gagal validasi domain. */
public class InvalidBootstrapInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidBootstrapInputException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
