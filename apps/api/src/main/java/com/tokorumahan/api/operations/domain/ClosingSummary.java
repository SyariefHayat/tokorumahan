package com.tokorumahan.api.operations.domain;

import java.time.LocalDate;
import java.util.UUID;

/** Ringkasan lintas modul sebelum penutupan harian (SAL + FIN + INV, REQ-F-OPS-005). */
public record ClosingSummary(
        long dailyOperationId,
        UUID businessUnitId,
        LocalDate operationDate,
        long openingBalance,
        int transactionCount,
        long totalSales,
        long cashReceived,
        long receivablePayments,
        long bonCreated,
        long expenses,
        long ownerWithdrawals,
        long stockPurchases,
        long transfersNet,
        long expectedCash,
        int lowOrEmptyStockCount,
        int pendingSyncCount) {}
