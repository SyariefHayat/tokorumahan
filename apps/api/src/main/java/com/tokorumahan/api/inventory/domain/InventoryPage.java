package com.tokorumahan.api.inventory.domain;

import java.util.List;

public record InventoryPage<T>(
        List<T> items,
        int page,
        int perPage,
        long total) {}
