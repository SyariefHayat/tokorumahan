# Sync — Requirements

> Requirements untuk kemampuan offline dan sinkronisasi. Aturan lintas modul mengikuti Constitution; keputusan lintas modul dicatat pada Decision Log.

## Cakupan dan aktor

Sync menyimpan transaksi yang didukung ketika koneksi tidak tersedia, mengirim antrean saat koneksi pulih, mencegah duplikasi, menampilkan status, dan menandai konflik untuk ditinjau. Kebutuhan wajib saat ini mencakup penjualan offline. Modul bisnis lain harus menyatakan operasi mana yang boleh offline sebelum operasi itu dimasukkan ke antrean.

Kasir menjadi aktor utama pencatatan penjualan offline. Pemilik meninjau konflik stok. Sync berkolaborasi dengan SAL, CRD, FIN, dan INV untuk perintah transaksi; AUTH/USR untuk identitas/otorisasi; AUD untuk audit; serta NTF untuk peringatan yang relevan.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                                                                                            | Prioritas |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-OFF-001` | Sistem **HARUS** tetap mengizinkan Kasir mencatat transaksi penjualan ketika koneksi internet terputus.                                                                                                                         | Wajib     |
| `REQ-F-OFF-002` | Sistem **HARUS** menyimpan data transaksi offline pada perangkat secara lokal hingga berhasil tersinkron ke penyimpanan pusat.                                                                                                  | Wajib     |
| `REQ-F-OFF-003` | Data transaksi offline **HARUS** tetap tersedia setelah aplikasi ditutup atau perangkat dimulai ulang.                                                                                                                          | Wajib     |
| `REQ-F-OFF-004` | Sistem **HARUS** menyinkronkan transaksi offline secara otomatis ketika koneksi internet kembali tersedia.                                                                                                                      | Wajib     |
| `REQ-F-OFF-005` | Sistem **HARUS** mencegah transaksi yang sama tersimpan lebih dari satu kali ketika sinkronisasi diulang.                                                                                                                       | Wajib     |
| `REQ-F-OFF-006` | Sistem **HARUS** menampilkan status koneksi dan jumlah transaksi yang belum tersinkron.                                                                                                                                         | Wajib     |
| `REQ-F-OFF-007` | Sistem **HARUS** menggunakan identitas transaksi unik yang dibuat pada perangkat agar transaksi offline dapat dikenali saat sinkronisasi.                                                                                       | Wajib     |
| `REQ-F-OFF-008` | Jika dua perangkat membuat transaksi ketika sama-sama offline dan menyebabkan stok tidak mencukupi setelah sinkronisasi, sistem **HARUS** mempertahankan transaksi yang sudah terjadi dan menandai stok untuk ditinjau Pemilik. | Wajib     |
| `REQ-F-OFF-009` | Sistem **HARUS** menyinkronkan data antarperangkat sehingga transaksi yang dibuat dari satu perangkat dapat dilihat pada perangkat lain setelah koneksi tersedia.                                                               | Wajib     |
| `REQ-F-OFF-010` | Sistem **HARUS** menampilkan peringatan apabila data lokal belum berhasil disinkronkan.                                                                                                                                         | Wajib     |
| `REQ-F-OFF-011` | Sistem **HARUS** mencegah pengiriman ulang data yang sama menghasilkan penggandaan penjualan, pembayaran bon, atau pergerakan stok.                                                                                             | Wajib     |

## Kebutuhan lintas modul

| ID                | Dampak pada Sync                                                                                       |
| ----------------- | ------------------------------------------------------------------------------------------------------ |
| `REQ-F-SAL-014`   | Penjualan offline memiliki identitas klien dan tidak digandakan saat retry.                            |
| `REQ-NFR-REL-05`  | Data transaksi yang didukung tetap dapat disimpan lokal saat internet terputus.                        |
| `REQ-NFR-REL-06`  | Kegagalan penyimpanan lokal atau server tidak boleh ditampilkan sebagai berhasil.                      |
| `REQ-NFR-SEC-06`  | Data offline disimpan pada penyimpanan lokal browser yang terisolasi dari origin situs lain.           |
| `REQ-NFR-COMP-02` | Fitur offline memakai penyimpanan lokal yang tersedia pada browser/perangkat yang didukung.            |
| `CON-08`          | Identitas unik yang sama aman dipakai ulang; ID sama dengan isi berbeda ditolak atau ditandai konflik. |
| `CON-09`          | Data menunggu pengakuan server tetap tersimpan; status dan konflik ditampilkan dengan benar.           |

## Acceptance Criteria

| ID            | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                               |
| ------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-SYNC-001` | **Given** perangkat memiliki aplikasi dan data operasional yang diperlukan, **when** koneksi terputus, **then** Kasir tetap dapat membuat penjualan dan menyimpannya lokal tanpa menyatakan transaksi telah diterima server. (`REQ-F-OFF-001`, `REQ-NFR-REL-05`, `REQ-NFR-COMP-02`)                                                               |
| `AC-SYNC-002` | **Given** transaksi berhasil disimpan ke outbox lokal, **when** aplikasi ditutup atau perangkat dimulai ulang sebelum server mengakui transaksi, **then** transaksi dan identitasnya tetap ada di penyimpanan lokal yang terisolasi dan belum ditandai tersinkron. (`REQ-F-OFF-002`, `REQ-F-OFF-003`, `REQ-NFR-SEC-06`)                           |
| `AC-SYNC-003` | **Given** antrean memuat transaksi tertunda dan koneksi pulih, **when** layanan sinkronisasi tersedia, **then** sistem otomatis mulai mengirim transaksi tanpa pengguna harus membuat ulang transaksi. (`REQ-F-OFF-004`)                                                                                                                          |
| `AC-SYNC-004` | **Given** pengiriman terputus atau tidak mendapat respons, **when** sistem melakukan retry, **then** transaksi tetap berada di outbox dan dikirim ulang dengan identitas klien yang sama. (`REQ-F-OFF-002`, `REQ-F-OFF-007`, `CON-08`)                                                                                                            |
| `AC-SYNC-005` | **Given** server telah memproses `client_uuid` dan payload tertentu, **when** payload identik dikirim ulang, **then** server mengembalikan hasil sebelumnya dan tidak membuat penjualan kedua. (`REQ-F-OFF-005`, `REQ-F-OFF-011`, `REQ-F-SAL-014`)                                                                                                |
| `AC-SYNC-006` | **Given** perangkat online atau offline, **when** pengguna melihat status sinkronisasi, **then** antarmuka menampilkan status koneksi dan jumlah transaksi yang menunggu pengakuan server. (`REQ-F-OFF-006`)                                                                                                                                      |
| `AC-SYNC-007` | **Given** klien membuat transaksi offline, **when** transaksi masuk ke outbox, **then** klien membuat identitas unik dan menggunakan kembali identitas itu pada semua retry untuk transaksi tersebut. (`REQ-F-OFF-007`, `CON-08`)                                                                                                                 |
| `AC-SYNC-008` | **Given** dua perangkat offline menjual stok yang sama dan stok tidak mencukupi setelah sinkronisasi, **when** server menerima transaksi, **then** transaksi tetap dicatat dan diakui, sementara Inventory membuat penanda stok untuk ditinjau Pemilik. Sinkronisasi transaksi dan status peninjauan stok ditampilkan terpisah. (`REQ-F-OFF-008`) |
| `AC-SYNC-009` | **Given** transaksi dari satu perangkat telah diakui server, **when** perangkat lain tersambung dan memuat data terbaru, **then** transaksi tersebut dapat dilihat pada perangkat lain sesuai hak akses. (`REQ-F-OFF-009`)                                                                                                                        |
| `AC-SYNC-010` | **Given** ada transaksi lokal yang belum berhasil dikirim atau diproses, **when** pengguna melihat aplikasi, **then** sistem memberi peringatan yang menunjukkan ada data belum tersinkron dan tidak menyebutnya berhasil. (`REQ-F-OFF-010`, `REQ-NFR-REL-06`)                                                                                    |
| `AC-SYNC-011` | **Given** batch berisi penjualan, pembayaran bon, atau pergerakan stok dengan identitas yang sudah diproses, **when** batch atau item dikirim ulang, **then** server tidak menggandakan catatan bisnis maupun dampaknya. (`REQ-F-OFF-005`, `REQ-F-OFF-011`, `CON-08`)                                                                             |
| `AC-SYNC-012` | **Given** sebuah `client_uuid` sudah terikat pada payload yang diproses, **when** klien mengirim isi berbeda memakai ID yang sama, **then** server menolak atau mencatat konflik dan tidak mengganti hasil yang telah tersimpan. (`CON-08`)                                                                                                       |
| `AC-SYNC-013` | **Given** penyimpanan lokal gagal atau server menolak/mengalami kegagalan, **when** operasi belum diakui, **then** aplikasi tidak menampilkan sukses tersinkron dan data yang masih dapat dipulihkan tetap terlihat untuk ditangani. (`REQ-NFR-REL-06`, `CON-09`)                                                                                 |

## Batas dan keputusan yang berlaku

- Perangkat boleh beroperasi offline tanpa batas durasi tetap. Antrean dibatasi kapasitas penyimpanan lokal perangkat; beberapa perangkat boleh offline bersamaan. Konflik stok setelah sinkronisasi tetap ditandai untuk Pemilik.
- Unlock offline dikelola AUTH: maksimal 5 percobaan PIN salah berturut-turut dan verifier berlaku 7 hari sejak autentikasi online terakhir. USR menyediakan status akun dan kredensial.
- Sinkronisasi antarperangkat memerlukan koneksi ke backend; tidak ada server lokal/LAN dalam cakupan.
- Jika konflik stok terjadi, transaksi yang telah dibuat tetap dipertahankan. Pemilik menghitung stok fisik, membuat penyesuaian dengan alasan, lalu menutup penanda setelah rekonsiliasi tercatat.
