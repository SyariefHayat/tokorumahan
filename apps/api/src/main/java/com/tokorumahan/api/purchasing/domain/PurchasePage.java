package com.tokorumahan.api.purchasing.domain;

import java.util.List;

public record PurchasePage<T>(
        List<T> items,
        int page,
        int perPage,
        long total) {}
