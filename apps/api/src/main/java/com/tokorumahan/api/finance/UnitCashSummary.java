package com.tokorumahan.api.finance;

import java.util.UUID;

/** Ringkasan saldo dan rincian arus kas untuk satu unit usaha (CON-01, CON-02, REQ-F-FIN-012). */
public record UnitCashSummary(
        UUID businessUnitId,
        String businessUnitCode,
        String businessUnitName,
        long openingBalance,
        long balance,
        long cashSales,
        long receivablePayments,
        long expenses,
        long ownerWithdrawals,
        long transfersIn,
        long transfersOut,
        long stockPurchases,
        long cashDifference) {}
