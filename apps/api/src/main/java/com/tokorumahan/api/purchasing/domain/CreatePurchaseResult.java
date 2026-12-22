package com.tokorumahan.api.purchasing.domain;

public record CreatePurchaseResult(
        StockPurchase purchase,
        boolean idempotentReplay) {}
