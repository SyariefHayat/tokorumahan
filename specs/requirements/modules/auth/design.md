# Authentication (AUTH) — Design

> Rancangan login PIN, sesi server, penguncian, dan unlock offline terbatas.

## Tanggung jawab dan batas modul

AUTH memverifikasi PIN terhadap akun aktif yang dikelola USR, membuat dan memvalidasi sesi server, menangani login, unlock, logout, dan status sesi. AUTH tidak memiliki profil akun, aturan pembuatan pengguna, perubahan peran/status, ataupun reset PIN.

| Kolaborator     | Tanggung jawab yang dipakai AUTH                                                                                                     |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| USR             | Menyediakan identitas login, hash PIN, peran, dan status akun.                                                                       |
| AUD             | Menerima aktor dari konteks sesi dan mencatat aktivitas autentikasi penting sesuai kebijakan audit.                                  |
| SYNC            | Meminta sesi/otorisasi online sebelum mengirim antrean; menandai transaksi unlock offline untuk peninjauan jika akun tidak lagi sah. |
| PWA             | Mengunci UI setelah lima menit dan memverifikasi PIN lokal untuk fungsi offline yang dibatasi.                                       |
| Semua modul API | Memvalidasi token/sesi dan menegakkan izin operasinya masing-masing pada backend.                                                    |

Dependensi AUTH menuju USR untuk data akun. Modul bisnis tidak mempercayai status frontend dan memeriksa sesi/otorisasi di backend.

## Model data dan kredensial

| Entitas         | Tanggung jawab                                                                                                                     |
| --------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| `user_sessions` | Sesi server yang terikat ke akun, dapat divalidasi/dicabut, serta memiliki status aktif/terkunci dan masa berlaku yang dibutuhkan. |

`users` dan hash PIN dimiliki USR. Server memverifikasi hash Argon2id dengan parameter minimum 19 MiB, 2 iterasi, paralelisme 1; parameter ditinjau dengan benchmark deployment. PIN dan bearer token tidak boleh ditulis ke log (`CON-11`). Token hanya berada di memori aplikasi klien; tidak disimpan di Web Storage atau IndexedDB sesuai Decision Log #13.

Verifier offline adalah turunan PIN yang dibuat lokal dengan salt acak per perangkat melalui PBKDF2-HMAC-SHA256 WebCrypto. PIN dan hash PIN server tidak disimpan di perangkat. Verifier disimpan di IndexedDB, dikaitkan dengan akun/perangkat, dan berlaku tujuh hari sejak autentikasi online terakhir. Batas unlock lokal adalah lima percobaan PIN salah berturut-turut; autentikasi online diperlukan untuk membuka kembali setelah batas terlampaui (Decision Log #11, #13).

## Siklus sesi

```mermaid
stateDiagram-v2
    [*] --> Anonymous
    Anonymous --> Active: login online berhasil
    Active --> Locked: 5 menit tanpa aktivitas
    Locked --> Active: unlock online berhasil
    Locked --> OfflineUnlocked: verifier lokal valid
    OfflineUnlocked --> Locked: timeout / logout
    OfflineUnlocked --> Active: autentikasi online setelah koneksi pulih
    Active --> Anonymous: logout
    OfflineUnlocked --> Anonymous: logout
```

- Login online menolak kredensial salah dan akun nonaktif tanpa mengungkap keberadaan akun.
- Lima kegagalan login online berturut-turut per akun memicu jeda 15 menit; login berhasil mengatur ulang penghitung (Decision Log #13).
- Sesi terkunci setelah lima menit tanpa aktivitas. Hanya unlock dan logout yang tersedia sampai autentikasi ulang berhasil.
- Unlock online memvalidasi PIN dan status akun di server, memperbarui sesi, dan memperbarui verifier perangkat.
- Reset PIN atau penonaktifan akun oleh USR mencabut seluruh sesi server akun tersebut.

## Unlock offline

- Unlock lokal hanya melanjutkan pengguna terakhir yang masuk pada perangkat tersebut dan membuka fungsi yang secara eksplisit didukung offline.
- Unlock offline tidak membuat token sesi server. Operasi Pemilik atau API yang memerlukan koneksi tetap terkunci.
- Verifier kedaluwarsa, pergantian akun, logout, atau lima percobaan gagal mengharuskan autentikasi online sesuai keputusan final.
- Setelah koneksi pulih, autentikasi online diperlukan sebelum SYNC mengirim antrean. SYNC menangani peninjauan transaksi jika akun dinonaktifkan atau PIN direset saat perangkat offline.
- IndexedDB dan penghitung lokal tidak melindungi perangkat yang dikuasai pihak lain; server tetap memvalidasi ulang sesi dan otorisasi saat menerima operasi.

## API dan edge cases

Operasi AUTH pada SDD mencakup `POST /auth/login`, `POST /auth/unlock`, `POST /auth/logout`, dan `GET /auth/me`. Skema request/response, status HTTP, dan peran mengikuti OpenAPI (`CON-07`); daftar ini bukan kontrak alternatif.

| Kondisi                                                      | Perilaku                                                                                                  |
| ------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------- |
| Identitas/PIN salah atau akun nonaktif                       | Tolak login, terapkan pembatasan percobaan, dan jangan ungkap apakah akun terdaftar.                      |
| Login online gagal lima kali berturut-turut                  | Terapkan jeda 15 menit; login berhasil mengatur ulang penghitung.                                         |
| Sesi terkunci memanggil operasi selain unlock/logout         | Tolak permintaan sampai autentikasi ulang berhasil.                                                       |
| Unlock offline memakai verifier yang kedaluwarsa/terkunci    | Tolak unlock dan minta autentikasi online.                                                                |
| Akun dinonaktifkan atau PIN direset ketika perangkat offline | Cabut sesi server; saat koneksi pulih, AUTH/USR menyediakan status ke SYNC untuk peninjauan transaksi.    |
| Reload halaman                                               | Token memori hilang; minta login online atau verifier lokal yang masih berlaku untuk fungsi offline saja. |

## Keamanan dan konsistensi

Komunikasi autentikasi memakai HTTPS/TLS. PIN dan token tidak dicatat. Status sesi server, status akun, dan peran diperiksa di backend untuk setiap operasi. Migration sesi mengikuti Flyway (`CON-14`); AUTH tidak mengubah skema USR secara mandiri.
