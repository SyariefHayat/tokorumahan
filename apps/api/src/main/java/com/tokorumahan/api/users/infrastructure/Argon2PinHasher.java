package com.tokorumahan.api.users.infrastructure;

import com.tokorumahan.api.users.domain.PinHasher;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Implementasi hashing PIN menggunakan Argon2id sesuai Decision Log #13:
 * minimum 19 MiB (19456 KiB), 2 iterasi, paralelisme 1, salt 16 byte, hash 32 byte.
 */
@Component
public class Argon2PinHasher implements PinHasher {

    private static final int SALT_LENGTH_BYTES = 16;
    private static final int HASH_LENGTH_BYTES = 32;
    private static final int PARALLELISM = 1;
    private static final int MEMORY_KIB = 19 * 1024;
    private static final int ITERATIONS = 2;

    private final Argon2PasswordEncoder encoder = new Argon2PasswordEncoder(
            SALT_LENGTH_BYTES,
            HASH_LENGTH_BYTES,
            PARALLELISM,
            MEMORY_KIB,
            ITERATIONS);

    @Override
    public String hash(String rawPin) {
        return encoder.encode(rawPin);
    }

    @Override
    public boolean matches(String rawPin, String encodedHash) {
        return encoder.matches(rawPin, encodedHash);
    }
}
