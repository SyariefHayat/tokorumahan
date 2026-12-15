package com.tokorumahan.api.users;

import java.time.Instant;

/** Hasil pencatatan kegagalan login/verifikasi PIN pada akun pengguna. */
public record FailedLoginResult(int failedLoginCount, Instant lockedUntil) {

    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }
}
