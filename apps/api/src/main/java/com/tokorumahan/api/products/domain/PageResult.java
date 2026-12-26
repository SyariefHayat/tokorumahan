package com.tokorumahan.api.products.domain;

import java.util.List;

public record PageResult<T>(List<T> items, int page, int perPage, long total) {
}
