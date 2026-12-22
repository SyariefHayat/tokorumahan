package com.tokorumahan.api.inventory;

import java.math.BigDecimal;

/** Rincian batch aktual yang dialokasikan untuk penelusuran HPP dan audit (CON-05). */
public record BatchAllocation(
        long batchId,
        BigDecimal quantity,
        BigDecimal unitCost,
        long sellingPrice,
        boolean deficit) {}
