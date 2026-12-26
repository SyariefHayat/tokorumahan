package com.tokorumahan.api.sales.domain;

import java.time.Instant;
import java.util.UUID;

/** Filter pencarian riwayat transaksi penjualan. */
public record SaleSearchFilter(
        UUID businessUnitId,
        Instant fromInclusive,
        Instant toExclusive,
        String saleNumber,
        Long productId,
        Long customerId,
        Long cashierId,
        String status,
        int page,
        int perPage) {}
