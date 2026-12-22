package com.tokorumahan.api.auth.domain;

import java.time.Duration;

/** Kebijakan keamanan sesi dan batas percobaan login (Decision Log #13, CON-11). */
public final class AuthPolicy {

    public static final int MAX_CONSECUTIVE_FAILURES = 5;
    public static final Duration LOGIN_LOCKOUT_DURATION = Duration.ofMinutes(15);
    public static final Duration IDLE_LOCK_DURATION = Duration.ofMinutes(5);
    public static final Duration SESSION_TTL = Duration.ofHours(24);

    private AuthPolicy() {
    }
}
