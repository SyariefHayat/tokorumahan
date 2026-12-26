package com.tokorumahan.api.inventory;

import java.time.Instant;
import java.util.UUID;

/** Domain event yang diterbitkan saat saldo stok suatu produk mencapai nol (AC-INV-016). */
public record StockDepletedEvent(
        UUID businessUnitId,
        long productId,
        String productName,
        Instant occurredAt) {}
