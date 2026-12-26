package com.tokorumahan.api.finance.domain;

public record IdempotentResult<T>(T value, boolean idempotentReplay) {}
