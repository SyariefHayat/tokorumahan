package com.tokorumahan.api.products.domain;

import java.util.UUID;

public record ProductSearchFilter(
        UUID businessUnitId,
        String query,
        Long categoryId,
        String barcode,
        Boolean active,
        int page,
        int perPage) {
}
