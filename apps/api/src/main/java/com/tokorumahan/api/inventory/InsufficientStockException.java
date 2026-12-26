package com.tokorumahan.api.inventory;

/** Exception publik modul Inventory ketika stok tersedia tidak mencukupi alokasi yang diminta (409). */
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String message) {
        super(message);
    }
}
