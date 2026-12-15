package com.tokorumahan.api.auth;

import java.util.Optional;

/** API publik modul Authentication (AUTH). */
public interface AuthApi {

    /** Memvalidasi Bearer token dan mengembalikan konteks sesi (aktif atau terkunci). */
    Optional<AuthenticatedSession> resolveSession(String rawBearerToken);

    /** Mencabut seluruh sesi server milik suatu akun (mis. saat reset PIN atau nonaktif). */
    void revokeAllSessionsForUser(long userId);
}
