# Identity (AUTH/USR) — Requirements

> Kebutuhan akun, autentikasi PIN, sesi, dan otorisasi pengguna Pemilik/Kasir.

## Cakupan dan aktor

Identity mengelola identitas pengguna dan peran (USR), serta login, unlock, logout, dan status sesi (AUTH). Hanya ada dua peran aplikasi: Pemilik dan Kasir. Seluruh otorisasi wajib ditegakkan backend pada tiap operasi; pembatasan menu di frontend hanya untuk pengalaman penggunaan.

Pemilik mengelola akun dan PIN anggota Rumahan. Setiap pengguna memakai identitas dan PIN pribadi, termasuk saat perangkat dipakai bergantian. Akun yang sama boleh digunakan dari perangkat berbeda.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                | Prioritas |
| --------------- | ----------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-USR-001` | Sistem **HARUS** menyediakan akun unik untuk setiap anggota Rumahan yang menggunakan sistem.                                        | Wajib     |
| `REQ-F-USR-002` | Sistem **HARUS** mengautentikasi pengguna menggunakan identitas pengguna dan PIN pribadi.                                           | Wajib     |
| `REQ-F-USR-003` | Sistem **HARUS** mengizinkan Pemilik membuat pengguna dan menetapkan PIN awal masing-masing pengguna.                               | Wajib     |
| `REQ-F-USR-004` | Sistem **HARUS** membatasi pengaturan ulang PIN hanya kepada Pemilik.                                                               | Wajib     |
| `REQ-F-USR-005` | Sistem **HARUS** menerapkan hak akses Pemilik dan Kasir sesuai matriks izin modul ini.                                              | Wajib     |
| `REQ-F-USR-006` | Sistem **HARUS** mengunci sesi pengguna secara otomatis setelah 5 menit tanpa aktivitas.                                            | Wajib     |
| `REQ-F-USR-007` | Sistem **HARUS** meminta autentikasi ulang setelah sesi terkunci. Saat offline, unlock memakai verifier lokal sesuai keputusan #11. | Wajib     |
| `REQ-F-USR-008` | Sistem **HARUS** mencatat identitas pengguna pada transaksi dan aktivitas penting, bukan hanya identitas perangkat.                 | Wajib     |
| `REQ-F-USR-009` | Sistem **HARUS** mengizinkan pengguna masuk dari perangkat berbeda dengan akun yang sama dan menampilkan data yang tersinkron.      | Wajib     |
| `REQ-F-USR-010` | Sistem **HARUS** menyediakan riwayat aktivitas pengguna yang dapat diperiksa Pemilik.                                               | Wajib     |
| `REQ-F-USR-011` | Sistem **HARUS** menolak akses ke fungsi yang tidak diizinkan dan menampilkan pesan yang dapat dipahami pengguna.                   | Wajib     |

## Matriks izin

Pemeriksaan selalu dilakukan di backend. Rincian akses per endpoint harus konsisten dengan kontrak API dan kebutuhan modul terkait.

| Izin                                                                                    | Pemilik | Kasir |
| --------------------------------------------------------------------------------------- | :-----: | :---: |
| Melihat produk, harga jual, dan stok yang diperlukan untuk melayani penjualan           |   Ya    |  Ya   |
| Mengelola produk, harga, kulakan, batch, dan stok                                       |   Ya    | Tidak |
| Membuat transaksi penjualan, mencatat bon/pembayaran bon, dan melihat transaksi sendiri |   Ya    |  Ya   |
| Melihat semua transaksi                                                                 |   Ya    | Tidak |
| Mengoreksi transaksi dengan alasan dan jejak perubahan                                  |   Ya    |  Ya   |
| Membatalkan transaksi                                                                   |   Ya    | Tidak |
| Mencatat pengeluaran operasional                                                        |   Ya    |  Ya   |
| Mencatat penarikan rumah tangga atau transfer antarunit                                 |   Ya    | Tidak |
| Melihat laporan keuangan/keuntungan dan audit lengkap                                   |   Ya    | Tidak |
| Melihat dashboard operasional terbatas                                                  |   Ya    |  Ya   |
| Membuat pengguna dan mengatur ulang PIN                                                 |   Ya    | Tidak |
| Membuka/menutup operasional dan mengoreksi data hari sebelumnya                         |   Ya    | Tidak |

Matriks ini merangkum izin lintas modul; kebutuhan rinci dan acceptance criteria tiap operasi tetap berada pada modul pemiliknya. Koreksi data operasional hari sebelumnya hanya untuk Pemilik ([Decision Log #12](../../decision-log.md)).

## Kebutuhan lintas modul

| ID                               | Dampak pada Identity                                                                                                                 |
| -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| `REQ-NFR-SEC-01`                 | PIN/kredensial disimpan sebagai hash yang aman, bukan teks biasa.                                                                    |
| `REQ-NFR-SEC-02`                 | Otorisasi diperiksa backend untuk fungsi penting.                                                                                    |
| `REQ-NFR-SEC-03`                 | Sesi terkunci setelah lima menit tidak aktif dan meminta autentikasi ulang.                                                          |
| `REQ-NFR-SEC-04`                 | Pengaturan ulang PIN hanya oleh Pemilik.                                                                                             |
| `REQ-NFR-SEC-05`                 | Komunikasi autentikasi perangkat-server dilindungi HTTPS/TLS.                                                                        |
| `REQ-F-OFF-001`–`REQ-F-OFF-003`  | Sesi yang terkunci dapat dibuka lokal untuk melanjutkan fungsi offline yang didukung; kredensial rahasia tidak disimpan sebagai PIN. |
| `REQ-F-AUD-001`, `REQ-F-AUD-002` | Aktivitas penting membawa identitas aktor dan informasi perubahan untuk audit.                                                       |

## Acceptance Criteria

| ID          | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `AC-ID-001` | **Given** anggota Rumahan memakai aplikasi, **when** Pemilik membuat akun, **then** setiap akun mempunyai identitas unik dan tidak dapat dibuat duplikat. (`REQ-F-USR-001`)                                                                                                                                                                                                                                                                                                                                                                            |
| `AC-ID-002` | **Given** pengguna memasukkan identitas dan PIN yang benar untuk akun aktif melalui koneksi terlindungi, **when** autentikasi berhasil, **then** sistem mengaitkan sesi dengan akun dan peran tersebut; PIN tidak dikirim ke log dan verifikasi memakai hash kredensial yang aman. (`REQ-F-USR-002`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-05`, `CON-11`, Decision Log #13)                                                                                                                                                                                   |
| `AC-ID-003` | **Given** Pemilik membuat akun anggota, **when** identitas, peran, dan PIN awal valid, **then** akun dapat dibuat dan kredensial disimpan dalam bentuk hash; upaya pembuatan oleh Kasir ditolak. (`REQ-F-USR-003`, `REQ-NFR-SEC-01`, `CON-10`)                                                                                                                                                                                                                                                                                                         |
| `AC-ID-004` | **Given** PIN pengguna perlu diatur ulang, **when** Pemilik mengirim pengaturan ulang, **then** hash PIN baru disimpan, PIN lama tidak lagi dapat mengautentikasi, dan semua sesi server pengguna dicabut; permintaan Kasir ditolak. (`REQ-F-USR-004`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-04`, `CON-10`, Decision Log #13)                                                                                                                                                                                                                                 |
| `AC-ID-005` | **Given** Pemilik atau Kasir meminta operasi, **when** backend memeriksa peran terhadap izin operasi, **then** operasi yang diizinkan berjalan dan operasi terlarang ditolak tanpa perubahan data. (`REQ-F-USR-005`, `REQ-NFR-SEC-02`, `CON-10`)                                                                                                                                                                                                                                                                                                       |
| `AC-ID-006` | **Given** sesi tidak menerima aktivitas selama lima menit, **when** batas waktu tercapai, **then** sesi terkunci; hanya unlock dan logout yang tersedia sampai autentikasi ulang berhasil. (`REQ-F-USR-006`, `REQ-NFR-SEC-03`)                                                                                                                                                                                                                                                                                                                         |
| `AC-ID-007` | **Given** sesi terkunci, **when** pengguna online memasukkan PIN benar, **then** sesi dapat dibuka kembali; ketika offline, verifier PBKDF2-HMAC-SHA256 lokal hanya berlaku untuk akun/perangkat yang membuatnya, selama paling lama tujuh hari dari autentikasi online terakhir dan ditolak setelah lima percobaan PIN salah berturut-turut hingga autentikasi online berhasil. Unlock offline tidak membuat token server; fungsi yang memerlukan koneksi tetap terkunci. (`REQ-F-USR-007`, `REQ-F-OFF-001`, `REQ-NFR-SEC-03`, Decision Log #11, #13) |
| `AC-ID-008` | **Given** aktivitas transaksi atau operasi penting dicatat, **when** aktivitas disimpan, **then** identitas pengguna terautentikasi dicatat sebagai aktor; identitas perangkat saja tidak cukup. (`REQ-F-USR-008`, `REQ-F-AUD-001`, `REQ-F-AUD-002`, `CON-12`)                                                                                                                                                                                                                                                                                         |
| `AC-ID-009` | **Given** pengguna masuk pada perangkat berbeda, **when** akun dan PIN valid, **then** akun dapat dipakai pada perangkat itu dan data bersama yang telah tersinkron dapat ditampilkan sesuai izinnya. (`REQ-F-USR-009`, `REQ-F-OFF-009`)                                                                                                                                                                                                                                                                                                               |
| `AC-ID-010` | **Given** Pemilik memeriksa riwayat aktivitas pengguna, **when** ia meminta riwayat, **then** catatan aktivitas yang diizinkan dapat diperiksa dan Kasir tidak dapat membaca log audit lengkap. (`REQ-F-USR-010`, `REQ-F-AUD-003`, `REQ-NFR-SEC-07`)                                                                                                                                                                                                                                                                                                   |
| `AC-ID-011` | **Given** pengguna mencoba fungsi di luar perannya, **when** backend memeriksa permintaan, **then** akses ditolak dengan pesan yang dapat dipahami dan tanpa membocorkan data terlindungi. (`REQ-F-USR-011`, `REQ-NFR-SEC-02`, `CON-10`)                                                                                                                                                                                                                                                                                                               |
| `AC-ID-012` | **Given** akun dinonaktifkan atau PIN diatur ulang saat perangkat offline, **when** server mengetahui keadaan itu saat koneksi kembali, **then** transaksi dari unlock offline ditandai untuk ditinjau Pemilik sesuai proses SYNC; data tidak diterima atau dibuang diam-diam. (`REQ-F-USR-005`, `REQ-NFR-SEC-02`, `CON-09`, `CON-10`, Decision Log #11, #13)                                                                                                                                                                                          |
| `AC-ID-013` | **Given** login online gagal berturut-turut untuk suatu akun, **when** terjadi kegagalan kelima, **then** login untuk akun tersebut ditunda 15 menit; login berhasil mengatur ulang penghitung kegagalan dan respons gagal tidak mengungkap apakah identitas akun terdaftar. (`REQ-F-USR-002`, `REQ-NFR-SEC-02`, Decision Log #13)                                                                                                                                                                                                                     |

## Batas modul

- AUTH mengelola autentikasi dan siklus sesi; USR mengelola identitas, peran, PIN, dan status akun.
- Unlock offline memakai verifier lokal dan parameter final pada [Decision Log #11](../../decision-log.md). Rincian antrean/peninjauan transaksi dimiliki SYNC.
- Pemilik saja dapat mengoreksi data operasional hari sebelumnya ([Decision Log #12](../../decision-log.md)); kewenangan koreksi transaksi penjualan tetap mengikuti modul Sales.
- Parameter hash, verifier offline, pembatasan login, dan penyimpanan sesi mengikuti [Decision Log #13](../../decision-log.md). Token server tidak disimpan di Web Storage.
