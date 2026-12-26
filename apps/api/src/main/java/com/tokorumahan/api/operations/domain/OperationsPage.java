package com.tokorumahan.api.operations.domain;

import java.util.List;

/** Halaman hasil daftar operasional harian. */
public record OperationsPage<T>(List<T> items, int page, int perPage, long total) {}
