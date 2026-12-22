package com.tokorumahan.api.users;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** API publik modul User (USR). */
public interface UserApi {

    /**
     * Menunjukkan apakah bootstrap akun Pemilik pertama masih diperlukan.
     * Tidak membuka data akun atau informasi sensitif.
     */
    boolean isOwnerBootstrapRequired();

    /** Mencari data autentikasi akun berdasarkan username (case-insensitive). */
    Optional<UserAuthRecord> findAuthRecordByUsername(String username);

    /** Mencari data autentikasi akun berdasarkan ID pengguna. */
    Optional<UserAuthRecord> findAuthRecordById(long userId);

    /** Memverifikasi PIN teks biasa terhadap hash Argon2id milik akun. */
    boolean verifyPin(String rawPin, String encodedPinHash);

    /** Menjalankan verifikasi Argon2id dummy untuk mencegah perbedaan waktu respons. */
    void runDummyPinCheck(String rawPin);

    /**
     * Mencatat satu kegagalan PIN secara atomik; mengunci akun selama {@code lockDuration}
     * ketika jumlah kegagalan berturut-turut mencapai {@code maxFailures}.
     */
    FailedLoginResult recordFailedLogin(long userId, Instant now, int maxFailures, Duration lockDuration);

    /** Mengatur ulang penghitung kegagalan login setelah autentikasi berhasil. */
    void resetLoginFailures(long userId, Instant now);
}
