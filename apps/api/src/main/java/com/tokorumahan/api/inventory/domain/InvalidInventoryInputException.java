package com.tokorumahan.api.inventory.domain;

import java.util.Map;

public class InvalidInventoryInputException extends com.tokorumahan.api.inventory.InvalidInventoryInputException {

    public InvalidInventoryInputException(String message, Map<String, String> fieldErrors) {
        super(message, fieldErrors);
    }
}
