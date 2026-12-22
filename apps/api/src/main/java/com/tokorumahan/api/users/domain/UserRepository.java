package com.tokorumahan.api.users.domain;

import com.tokorumahan.api.users.FailedLoginResult;
import com.tokorumahan.api.users.UserAuthRecord;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** Port persistensi akun pengguna dan status bootstrap Pemilik pertama. */
public interface UserRepository {

    boolean isBootstrapCompleted();

    boolean existsAnyUser();

    /**
     * Menyimpan akun Pemilik pertama dan menandai bootstrap selesai secara atomik
     * dalam satu transaksi database (CON-03).
     */
    UserAccount saveInitialOwnerAtomically(UserAccount owner);

    Optional<UserAuthRecord> findAuthRecordByUsername(String username);

    Optional<UserAuthRecord> findAuthRecordById(long userId);

    FailedLoginResult recordFailedLogin(long userId, Instant now, int maxFailures, Duration lockDuration);

    void resetLoginFailures(long userId, Instant now);
}
