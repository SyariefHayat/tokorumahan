package com.tokorumahan.api.inventory;

import java.util.Map;

/** Exception publik modul Inventory ketika parameter perintah persediaan tidak valid (422). */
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
