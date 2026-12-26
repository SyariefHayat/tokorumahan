package com.tokorumahan.api.inventory.domain;

public class InventoryForbiddenException extends RuntimeException {
    public InventoryForbiddenException() {
        super("Fitur persediaan ini hanya untuk Pemilik.");
    }
}
