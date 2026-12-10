# Identity (AUTH/USR) — Design

> Rancangan modul autentikasi (AUTH) dan pengelolaan pengguna/otorisasi (USR).

## Tanggung jawab dan batas modul

AUTH memvalidasi kredensial, menerbitkan serta memeriksa konteks sesi, mengunci dan membuka sesi, serta mengakhiri sesi. USR mengelola akun, peran, status, dan pengaturan ulang PIN. Modul bisnis meminta identitas aktor/peran melalui konteks autentikasi; setiap keputusan izin tetap ditegakkan pada backend.

| Modul terkait   | Tanggung jawab                                                                                                              |
| --------------- | --------------------------------------------------------------------------------------------------------------------------- |
| Semua modul API | Memeriksa aktor, status akun/sesi, peran, kepemilikan unit, dan izin sebelum operasi.                                       |
| AUD             | Menerima identitas aktor dan mencatat aktivitas penting.                                                                    |
| SYNC            | Memeriksa otorisasi saat transaksi online/sinkron; menandai transaksi unlock offline untuk tinjauan bila akun tak lagi sah. |
| PWA             | Mengunci UI setelah lima menit dan menyediakan unlock offline terbatas dengan verifier lokal.                               |

USR tidak mengimplementasikan aturan bisnis modul lain. Matriks izin di requirements adalah ringkasan; endpoint dan `x-roles` di kontrak API menjadi acuan antarmuka.

## Akun, kredensial, dan sesi

- Akun bersifat unik dan memuat identitas login, peran (`owner` atau `cashier`), status aktif/nonaktif, serta hash PIN server.
- PIN asli tidak disimpan atau ditulis ke log. Server menyimpan hash Argon2id dengan parameter minimum 19 MiB, 2 iterasi, paralelisme 1; parameter ditinjau melalui benchmark pada deployment.
- Setiap sesi terlindungi terkait dengan pengguna dan status sesi server. Backend memvalidasi token, status sesi, status akun, dan peran pada setiap permintaan.
- Aktivitas tanpa interaksi selama lima menit mengunci sesi. Saat terkunci, hanya unlock dan logout yang tersedia sesuai kontrak; permintaan lain ditolak.
- Login akun nonaktif ditolak. Pengaturan ulang PIN dan perubahan peran/status memerlukan Pemilik serta dicatat sebagai aktivitas penting.
- Bearer token hanya berada di memori aplikasi; token tidak disimpan di `localStorage`, `sessionStorage`, atau IndexedDB. Setelah reload, autentikasi online diperlukan sebelum mengakses API; bila offline, verifier lokal hanya membuka fungsi offline terbatas tanpa token server.
- Reset PIN atau penonaktifan akun mencabut semua sesi server pengguna. Satu akun boleh memiliki sesi aktif pada beberapa perangkat; catatan transaksi tetap menyimpan identitas manusia yang melakukan aktivitas, bukan hanya device ID.

## Alur login, lock, dan unlock

```mermaid
stateDiagram-v2
    [*] --> Anonymous
    Anonymous --> Active: login online berhasil
    Active --> Locked: 5 menit tanpa aktivitas
    Locked --> Active: unlock online berhasil
    Locked --> OfflineUnlocked: verifier lokal valid
    OfflineUnlocked --> Locked: timeout / logout
    OfflineUnlocked --> Active: autentikasi online saat koneksi pulih
    Active --> Anonymous: logout
    OfflineUnlocked --> Anonymous: logout
```

Login online memverifikasi identitas dan PIN terhadap akun aktif, lalu membuat konteks sesi. Login/unlock yang berhasil secara online memperbarui verifier perangkat. Penguncian lima menit berjalan juga saat offline.

### Unlock offline

- Verifier dibuat pada perangkat setelah autentikasi online; verifier lokal adalah turunan kunci lambat dengan salt acak, bukan PIN atau hash PIN server.
- Verifier memakai PBKDF2-HMAC-SHA256 melalui WebCrypto; biaya komputasi dipilih melalui pengukuran pada perangkat Android sasaran agar tetap menyulitkan tebakan tanpa membuat unlock terlalu lambat.
- Verifier hanya berlaku untuk pengguna dan perangkat pembuatnya, selama tujuh hari sejak autentikasi online terakhir.
- Lima percobaan PIN salah berturut-turut menolak unlock offline hingga autentikasi online berhasil. Login online menerapkan lima kegagalan berturut-turut per akun lalu jeda 15 menit; keberhasilan login mengatur ulang penghitung.
- Unlock offline hanya melanjutkan sesi lokal dan fungsi yang secara eksplisit tersedia offline; tidak menghasilkan token server. Aksi Pemilik yang memerlukan koneksi tetap memerlukan autentikasi online.
- Verifier dibersihkan saat logout, pergantian akun, atau ketika status nonaktif/reset PIN diketahui pada kontak berikutnya dengan server.
- IndexedDB tidak menjamin kerahasiaan terhadap orang yang menguasai profil perangkat; penghitung percobaan lokal dapat dilewati. Unlock offline hanya untuk fungsi terbatas, sedangkan server memvalidasi ulang akun dan otorisasi sebelum menerima operasi.
- Setelah koneksi kembali, autentikasi online diperlukan sebelum antrean dikirim. Bila akun sudah nonaktif atau PIN direset, SYNC menandai transaksi untuk ditinjau Pemilik. Token server tidak disimpan saat offline. Setelah reload, klien memerlukan login online atau unlock offline lokal untuk fitur offline saja.

## Otorisasi dan audit

- Backend melakukan pemeriksaan role pada setiap endpoint/domain operation; menyembunyikan UI tidak dianggap kontrol akses.
- Peran `owner` dan `cashier` mengikuti matriks izin modul requirements dan akses kontrak API.
- Akses yang tidak diizinkan ditolak tanpa menjalankan perubahan. Error tidak memuat PIN, token, hash, atau data sensitif.
- Audit menerima aktor yang berasal dari sesi server, termasuk identitas pengguna, waktu server, dan konteks operasi.
- Login PIN dibatasi lima kegagalan berturut-turut per akun dengan jeda 15 menit; login berhasil mengatur ulang penghitung ([Decision Log #13](../../decision-log.md)). Unlock offline tetap mengikuti Decision Log #11.

## Entitas logis dan integrasi API

| Entitas         | Tanggung jawab                                                                    |
| --------------- | --------------------------------------------------------------------------------- |
| `users`         | Identitas login, peran, hash PIN, status akun, dan metadata perubahan kredensial. |
| `user_sessions` | Sesi server yang dapat divalidasi/dicabut dan dikaitkan ke pengguna.              |

Pengelolaan skema mengikuti migration terversi. Operasi API mencakup login, unlock, logout, identitas sesi saat ini, daftar/detail pengguna, pembuatan/perubahan akun, dan reset PIN. Route, skema, status HTTP, serta `x-roles` harus sesuai kontrak API.

## Edge cases

| Kondisi                                     | Perilaku                                                                                                |
| ------------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| Identitas/PIN salah atau akun nonaktif      | Tolak autentikasi, terapkan pembatasan percobaan, dan jangan ungkap apakah PIN cocok.                   |
| Login online gagal lima kali berturut-turut | Terapkan jeda 15 menit pada akun; login berhasil mengatur ulang penghitung.                             |
| Kasir membuat akun atau reset PIN           | Tolak backend tanpa mengubah pengguna.                                                                  |
| Sesi terkunci mengakses endpoint lain       | Tolak sampai unlock; izinkan hanya operasi sesi yang ditentukan kontrak.                                |
| PIN direset atau akun dinonaktifkan         | Cabut semua sesi server; tolak permintaan terlindungi berikutnya.                                       |
| Halaman dimuat ulang                        | Token memori hilang; minta login online atau, jika offline, verifikasi lokal untuk fungsi offline saja. |
| Verifier offline kedaluwarsa/terkunci       | Minta autentikasi online; jangan membuka fungsi offline.                                                |
| Jaringan pulih setelah unlock offline       | Minta autentikasi online sebelum mengirim antrean; proses peninjauan akun dilakukan oleh SYNC.          |
| Akun yang sama digunakan di perangkat lain  | Izinkan login independen sesuai kebijakan sesi; audit tetap mengaitkan operasi ke identitas akun.       |

## Batas dan hal implementasi

- Batas percobaan dan jangka waktu verifier offline diputuskan di [Decision Log #11](../../decision-log.md).
- Parameter algoritma, rate limit, dan siklus sesi mengikuti [Decision Log #13](../../decision-log.md); parameter Argon2id dan PBKDF2 harus dibenchmark pada lingkungan sasaran.
- Detail pengiriman ulang/peninjauan transaksi offline dimiliki SYNC, bukan AUTH/USR.
