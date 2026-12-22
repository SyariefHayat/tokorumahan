package com.tokorumahan.api.users.domain;

/** Port hashing dan verifikasi PIN pengguna (Decision Log #13, CON-11). */
public interface PinHasher {

    String hash(String rawPin);

    boolean matches(String rawPin, String encodedHash);
}
