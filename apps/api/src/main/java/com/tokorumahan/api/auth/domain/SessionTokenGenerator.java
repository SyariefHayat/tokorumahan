package com.tokorumahan.api.auth.domain;

/** Port pembuat token sesi acak dan hash SHA-256 untuk penyimpanan aman di database. */
public interface SessionTokenGenerator {

    String generateRawToken();

    String hashToken(String rawToken);
}
