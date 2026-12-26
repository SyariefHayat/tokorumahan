package com.tokorumahan.api.credit.domain;

import java.util.List;

/** Halaman hasil pencarian modul Credit. */
public record CreditPage<T>(List<T> items, int page, int perPage, long total) {}
