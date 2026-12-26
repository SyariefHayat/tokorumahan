package com.tokorumahan.api.credit.domain;

import java.util.UUID;

/** Ringkasan jumlah bon terbuka dan total sisa piutang per pelanggan pada satu unit usaha. */
public record CustomerReceivableSummaryView(
        UUID businessUnitId,
        long customerId,
        String customerName,
        int openReceivables,
        long totalRemaining) {}
