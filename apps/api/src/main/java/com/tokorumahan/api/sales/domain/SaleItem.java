package com.tokorumahan.api.sales.domain;

import java.math.BigDecimal;
import java.util.List;

/** Item produk dalam transaksi penjualan beserta rincian alokasi batch aktual. */
public record SaleItem(
        Long id,
        long productId,
        String productName,
        BigDecimal quantity,
        long subtotal,
        List<SaleItemAllocation> allocations) {}
