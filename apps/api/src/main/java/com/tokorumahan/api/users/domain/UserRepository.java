package com.tokorumahan.api.users.domain;

/** Port persistensi akun pengguna dan status bootstrap Pemilik pertama. */
public interface UserRepository {

    boolean isBootstrapCompleted();

    boolean existsAnyUser();

    /**
     * Menyimpan akun Pemilik pertama dan menandai bootstrap selesai secara atomik
     * dalam satu transaksi database (CON-03).
     */
    UserAccount saveInitialOwnerAtomically(UserAccount owner);
}
