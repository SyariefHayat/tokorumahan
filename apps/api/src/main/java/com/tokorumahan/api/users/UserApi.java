package com.tokorumahan.api.users;

/** API publik modul User (USR). */
public interface UserApi {

    /**
     * Menunjukkan apakah bootstrap akun Pemilik pertama masih diperlukan.
     * Tidak membuka data akun atau informasi sensitif.
     */
    boolean isOwnerBootstrapRequired();
}
