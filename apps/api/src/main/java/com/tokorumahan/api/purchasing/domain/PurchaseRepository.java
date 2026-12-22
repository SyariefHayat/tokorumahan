package com.tokorumahan.api.purchasing.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi domain Purchasing (PUR). */
public interface PurchaseRepository {

    Optional<StockPurchase> findByClientUuid(UUID clientUuid);

    Optional<StockPurchase> findById(long purchaseId);

    StockPurchase createHeader(
            UUID businessUnitId,
            UUID clientUuid,
            LocalDate purchaseDate,
            long totalCost,
            boolean paidFromCash,
            String paymentStatus,
            String note,
            long createdBy,
            Instant now);

    List<StockPurchaseItem> saveItems(long purchaseId, List<StockPurchaseItem> items, Instant now);

    PurchasePage<StockPurchase> findPurchases(
            UUID businessUnitId,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage);

    PurchasePage<StockPurchaseItem> findProductPurchaseHistory(
            long productId,
            int page,
            int perPage);

    long sumTotalCost(UUID businessUnitId, LocalDate from, LocalDate to);
}
