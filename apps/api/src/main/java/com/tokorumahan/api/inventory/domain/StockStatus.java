package com.tokorumahan.api.inventory.domain;

import java.math.BigDecimal;

/** Status persediaan turunan dari saldo stok dan batas minimum (AC-INV-010). */
public enum StockStatus {
    AMAN("aman"),
    RENDAH("rendah"),
    HABIS("habis");

    private final String apiValue;

    StockStatus(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }

    public static StockStatus fromQuantity(BigDecimal stockQty, BigDecimal minStock) {
        BigDecimal qty = stockQty == null ? BigDecimal.ZERO : stockQty;
        BigDecimal min = minStock == null ? BigDecimal.ZERO : minStock;
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            return HABIS;
        }
        if (qty.compareTo(min) <= 0) {
            return RENDAH;
        }
        return AMAN;
    }
}
