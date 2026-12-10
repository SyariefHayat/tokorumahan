# Sync — Design

> Desain teknis modul Sync. Aturan wajib lintas modul mengikuti Constitution; autentikasi, modul bisnis, dan kontrak API didefinisikan pada dokumen modular terkait.

## Tanggung jawab dan batas modul

SYNC mengelola outbox lokal, pengiriman batch, idempotensi, status penerimaan server, sinkronisasi data yang diperlukan ke perangkat, dan penanda konflik. SYNC tidak memiliki aturan bisnis penjualan, piutang, kas, atau stok; modul bisnis pemilik data memvalidasi dan menyimpan perintah melalui antarmuka yang disepakati.

| Kolaborator | Tanggung jawab                                                                                      |
| ----------- | --------------------------------------------------------------------------------------------------- |
| SAL         | Membuat perintah penjualan offline dan memproses hasil sinkronisasi penjualan.                      |
| CRD / FIN   | Menyediakan operasi piutang/kas hanya jika dinyatakan mendukung offline oleh modul terkait.         |
| INV         | Menandai stok yang perlu ditinjau akibat transaksi offline bersamaan.                               |
| AUTH / USR  | Autentikasi online, konteks aktor dan pemeriksaan status akun. Unlock lokal berada pada batas AUTH. |
| AUD         | Mencatat tindakan sinkronisasi dan peninjauan konflik yang perlu diaudit.                           |
| NTF         | Menampilkan peringatan sinkronisasi/konflik sesuai kebijakan notifikasi.                            |

SYNC menerima kontrak perintah dari modul bisnis. Ia tidak membaca atau menulis tabel milik SAL, CRD, FIN, atau INV secara langsung.

## Penyimpanan lokal dan outbox

IndexedDB menyimpan data minimum untuk operasi offline yang didukung: app shell metadata, katalog/unit yang dibutuhkan, snapshot data operasional, outbox transaksi, `client_uuid`, status sinkronisasi, dan informasi kesalahan/konflik. PIN dan token server tidak disimpan di outbox.

Setiap item outbox menyimpan sekurang-kurangnya identitas unik, tipe perintah, aktor, unit usaha, payload, waktu lokal untuk pengurutan tampilan, status pengiriman, serta hasil/galat server setelah tersedia. Waktu perangkat tidak menjadi sumber waktu tepercaya untuk pencatatan pusat.

Data hanya dihapus dari outbox setelah server memberi hasil yang dikenali dan hasil itu disimpan aman di perangkat. Kegagalan simpan lokal tidak boleh menghasilkan status transaksi berhasil.

## State sinkronisasi

```mermaid
stateDiagram-v2
    [*] --> Pending: tersimpan di outbox
    Pending --> Sending: koneksi tersedia
    Sending --> Pending: timeout / koneksi putus
    Sending --> Failed: validasi ditolak
    Sending --> Acknowledged: server mencatat transaksi; dapat membuat penanda stok
    Sending --> Review: identitas/status akun perlu peninjauan Pemilik
    Review --> Acknowledged: server mengakui hasil setelah peninjauan
    Acknowledged --> [*]: hasil tersimpan lokal, outbox dibersihkan
```

Status koneksi merupakan indikator terpisah dari status transaksi. `Acknowledged` hanya diberikan setelah server mengakui. Konflik stok dapat menghasilkan transaksi `Acknowledged` dan penanda tinjauan Inventory secara bersamaan; status outbox tidak dibiarkan tertunda hanya karena stok perlu direkonsiliasi. `Failed` dan `Review` tetap terlihat; klien tidak mengubah payload yang sudah memakai `client_uuid` menjadi transaksi berbeda. Jika transaksi gagal perlu dikoreksi, modul bisnis terkait harus menyediakan alur koreksi yang mempertahankan referensi ke perintah asal.

## Alur sinkronisasi

```mermaid
sequenceDiagram
    participant U as Kasir PWA
    participant IDB as IndexedDB Outbox
    participant API as Sync API
    participant BIZ as Modul bisnis
    participant DB as PostgreSQL

    U->>IDB: Simpan transaksi + client_uuid
    IDB-->>U: Persist lokal, status Pending
    Note over U,IDB: Koneksi putus; transaksi tetap lokal
    U->>API: Kirim batch setelah koneksi pulih
    API->>DB: Cari client_uuid
    alt ID belum diproses
        API->>BIZ: Validasi hak akses dan aturan bisnis
        BIZ->>DB: Simpan transaksi dan dampak bisnis secara atomik
        DB-->>API: Commit + hasil
        API-->>IDB: ACK dan hasil pemrosesan
        IDB->>IDB: Simpan hasil, bersihkan outbox
    else ID dan payload sama telah diproses
        API-->>IDB: Kembalikan hasil terdahulu
        IDB->>IDB: Simpan ACK, bersihkan outbox
    else ID sama tetapi payload berbeda
        API-->>IDB: Konflik; jangan ubah hasil terdahulu
    end
```

## Aturan idempotensi dan batch

- Klien membuat UUID saat transaksi dibuat dan menyimpannya bersama transaksi lokal. Semua retry memakai UUID yang sama.
- Server memiliki constraint unik atas UUID perintah dan mengaitkannya ke hash/isi payload yang diproses.
- UUID dan payload sama: server mengembalikan hasil sebelumnya.
- UUID sama dengan payload berbeda: server menolak atau menyimpan status konflik; transaksi sebelumnya tidak diubah.
- Batch boleh berisi beberapa perintah, tetapi hasil dan status perlu dapat ditelusuri per item agar kegagalan satu item tidak membuat UI menandai semua item berhasil.
- Setiap dampak bisnis yang diterima harus atomik sesuai batas transaksi modul pemilik data.

## Konflik, retry, dan kegagalan

| Kondisi                                                            | Perilaku                                                                                                                                                                                                           |
| ------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Koneksi putus sebelum ACK                                          | Biarkan outbox `Pending`; retry UUID/payload sama saat koneksi kembali.                                                                                                                                            |
| Server menerima ulang ID dan isi sama                              | Kembalikan hasil terdahulu; jangan gandakan data atau dampaknya.                                                                                                                                                   |
| ID sama dipakai dengan isi berbeda                                 | Tolak atau tandai konflik; jangan ubah hasil pertama.                                                                                                                                                              |
| Dua perangkat menjual stok yang sama saat offline                  | Catat dan akui transaksi; buat penanda stok di Inventory. Tampilkan status sinkron dan peringatan peninjauan secara terpisah. Pemilik menghitung stok fisik, mencatat penyesuaian beralasan, lalu menutup penanda. |
| Validasi server gagal                                              | Simpan status/penyebab `Failed`, tampilkan pada daftar sinkronisasi, dan jangan hapus data lokal sebelum hasil diketahui.                                                                                          |
| Perangkat lokal penuh atau penyimpanan gagal                       | Jangan akui transaksi berhasil; tampilkan kegagalan penyimpanan.                                                                                                                                                   |
| Akun dinonaktifkan setelah transaksi dibuat melalui unlock offline | Setelah autentikasi online, tandai transaksi untuk ditinjau Pemilik sesuai keputusan AUTH; jangan menerima atau membuang tanpa jejak.                                                                              |
| Perangkat lain meminta data terbaru                                | Setelah tersambung, muat data bersama sesuai hak akses dan tunjukkan transaksi yang telah diakui server.                                                                                                           |

Penjualan pada konflik stok tidak dibatalkan otomatis. Inventory menutup penanda setelah Pemilik menghitung stok fisik dan mencatat penyesuaian beralasan. Transaksi asal dan seluruh riwayatnya tetap dipertahankan.

## Keamanan, privasi, dan batas offline

- IndexedDB bersifat terisolasi per origin browser dan hanya menyimpan data yang diperlukan untuk fungsi offline.
- PIN tidak pernah dimasukkan ke outbox; token autentikasi tidak ditulis ke log atau payload transaksi sebagai data bisnis.
- Saat perangkat kembali online, pengguna harus memiliki autentikasi server yang valid sebelum perintah diproses. Unlock offline tidak menghasilkan token server.
- Server memeriksa ulang aktor, status akun, hak akses, unit usaha, serta validasi domain ketika menerima batch.
- Offline tidak memiliki batas durasi tetap; antrean dibatasi ruang penyimpanan perangkat dan beberapa perangkat boleh offline bersamaan. Konflik ditandai untuk Pemilik. Sync antarperangkat tetap memerlukan backend; server lokal/LAN tidak didukung.
- Unlock lokal dimiliki AUTH: maksimal 5 percobaan salah berturut-turut, verifier berlaku 7 hari sejak autentikasi online terakhir. Unlock offline tidak menghasilkan token server. USR menyediakan status akun yang dipakai saat server memvalidasi antrean.

## API dan persistensi

Kontrak API final mengatur endpoint batch, bootstrap/status, format tiap perintah dan hasil, serta kode respons/konflik. Endpoint ringkasan yang dipakai modul adalah `POST /api/v1/sync/batch`, `GET /api/v1/sync/bootstrap`, dan `GET /api/v1/sync/records`; implementasi harus mengikuti kontrak OpenAPI.

Penyimpanan pusat mencatat status penerimaan dan pemrosesan sinkronisasi. Struktur tabel dan constraint dikelola melalui migration; `client_uuid` harus unik dan payload yang berbeda tidak boleh menimpa hasil sebelumnya.
