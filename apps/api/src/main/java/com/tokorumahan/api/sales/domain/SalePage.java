package com.tokorumahan.api.sales.domain;

import java.util.List;

/** Halaman hasil pencarian modul Sales. */
public record SalePage<T>(List<T> items, int page, int perPage, long total) {}
