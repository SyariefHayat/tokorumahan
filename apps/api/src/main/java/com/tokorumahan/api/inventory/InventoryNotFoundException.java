package com.tokorumahan.api.inventory;

/** Exception publik modul Inventory ketika entitas batch/persediaan tidak ditemukan (404). */
public class InventoryNotFoundException extends RuntimeException {

    public InventoryNotFoundException(String message) {
        super(message);
    }
}
