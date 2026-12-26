package com.tokorumahan.api.finance.domain;

import java.util.List;

public record FinancePage<T>(List<T> items, int page, int perPage, long total) {}
