# Reporting (RPT) — Design

> Rancangan query-model dashboard/laporan, agregasi lintas domain, hak akses, dan ekspor PDF.

## Tanggung jawab dan batas modul

RPT menyusun proyeksi baca dan laporan dari data domain yang dimiliki modul bisnis. RPT tidak menyimpan ulang ledger atau mengubah data transaksi. Semua data dipotong menurut unit usaha, tanggal operasional, periode laporan, dan hak akses aktor.

| Kolaborator | Data/layanan yang disediakan                                                            |
| ----------- | --------------------------------------------------------------------------------------- |
| AUTH / USR  | Identitas, peran, dan keputusan akses setiap permintaan laporan.                        |
| SAL         | Transaksi, item, pembayaran, pembatalan, koreksi, harga transaksi, dan identitas Kasir. |
| INV / PUR   | Stok, pergerakan, alokasi batch aktual, HPP, harga modal historis, dan pembelian.       |
| CRD         | Saldo piutang, bon, pembayaran, dan alokasi pembayaran.                                 |
| FIN         | Saldo serta kategori pergerakan kas, transfer, pengeluaran, dan penarikan.              |
| OPS         | Rekap serta status penutupan operasional per unit dan tanggal.                          |
| AUD         | Riwayat aktivitas yang boleh ditampilkan kepada Pemilik.                                |

RPT membaca melalui antarmuka publik modul pemilik atau model baca yang disetujui pada batas arsitektur. RPT tidak boleh menulis ke tabel domain modul lain.

## Model baca dan agregasi

Proyeksi logis dapat mencakup:

| Model baca           | Isi                                                                                                 |
| -------------------- | --------------------------------------------------------------------------------------------------- |
| Ringkasan penjualan  | Total penjualan, kas dari penjualan, nilai bon, serta pembayaran piutang sebagai kategori terpisah. |
| Penjualan per produk | Kuantitas dan nilai item terjual pada periode.                                                      |
| Laba kotor           | Pendapatan penjualan dikurangi HPP pada alokasi batch aktual yang tersimpan.                        |
| Piutang pelanggan    | Bon terbuka, sisa saldo, dan riwayat pembayaran per unit asal.                                      |
| Laporan kas          | Saldo awal, penerimaan, pengeluaran, penarikan, transfer, serta selisih per unit.                   |
| Stok dan pembelian   | Saldo/status stok, pergerakan masuk/keluar, dan riwayat pembelian.                                  |
| Aktivitas Kasir      | Penjualan, item, bon, pengeluaran, dan koreksi yang terikat ke aktor.                               |

Model ini adalah hasil baca yang dapat dibangun ulang dari data sumber, bukan pengganti catatan transaksi. Snapshot harga/modal yang tersimpan menjadi dasar laporan historis; RPT tidak menggunakan harga terkini untuk menghitung ulang HPP lama. View logis `v_product_stock`, `v_sale_profit`, `v_customer_receivables`, dan `v_daily_cash_expected` dapat digunakan jika mengikuti batas akses data serta migration proyek.

## Rumus dan semantik laporan

- Pembayaran piutang tidak menambah penjualan; nilai tersebut tampil sebagai penerimaan piutang.
- Bagian bon belum menjadi penerimaan kas sampai pembayaran benar-benar dicatat.
- HPP bersumber dari modal batch yang benar-benar dikeluarkan. Laba yang ditampilkan adalah laba kotor; pengeluaran dan penarikan ditampilkan sebagai kategori terpisah.
- Transfer kas memiliki sisi unit asal dan tujuan yang saling mengimbangi; transfer tidak dihitung sebagai pendapatan atau beban gabungan.
- Total gabungan menghitung nilai usaha sesuai kategori dan tidak menyatukan saldo kas lintas unit.
- Semua agregasi menerapkan tanggal bisnis, unit usaha, dan filter yang sama pada pembilang maupun perinciannya.

## Otorisasi dan keamanan hasil

- Otorisasi dilakukan di backend untuk dashboard, data JSON, pencarian, dan PDF; menyembunyikan tombol ekspor saja tidak cukup.
- Pemilik dapat membaca seluruh dashboard/laporan sesuai fungsi.
- Kasir dapat membaca harga dan stok untuk penjualan, dashboard terbatas, serta riwayat transaksinya sendiri. Kasir tidak dapat membaca seluruh transaksi, keuntungan, ringkasan keuangan, atau audit lengkap.
- Filter transaksi milik Kasir diterapkan server-side berdasarkan aktor sesi, bukan parameter pemilik yang dikirim klien.
- Pencarian tidak boleh mengungkap keberadaan transaksi di luar cakupan akses. Ekspor PDF menggunakan filter dan otorisasi yang sama dengan layar/endpoint sumber.

## Alur ekspor dan pencarian

```mermaid
sequenceDiagram
    participant U as Pemilik/Kasir
    participant API as Reporting API
    participant AUTH as AUTH/USR
    participant RPT as Query model RPT
    participant SRC as Modul domain

    U->>API: Minta laporan + periode/filter
    API->>AUTH: Validasi sesi, peran, dan cakupan aktor
    AUTH-->>API: Konteks akses
    API->>RPT: Validasi periode/filter
    RPT->>SRC: Ambil data agregat sesuai izin
    SRC-->>RPT: Hasil yang boleh dibaca
    RPT-->>API: Data laporan
    opt Ekspor PDF
        API->>RPT: Render hasil/filter yang sama ke PDF
    end
    API-->>U: Hasil JSON atau PDF
```

Pencarian dan agregasi menerima filter periode, unit, produk, pelanggan, serta nomor transaksi bila sesuai endpoint. Parameter pagination dan struktur response mengikuti kontrak API. Rentang tanggal kalender diinterpretasikan dengan zona bisnis, timestamp sumber tetap UTC.

## Endpoint dan edge cases

Kelompok endpoint laporan mengikuti kontrak API: `/dashboard`, ringkasan penjualan, penjualan per produk, laba, piutang, kas, stok, aktivitas Kasir, pencarian riwayat transaksi melalui endpoint pembacaan yang ditetapkan kontrak, serta ekspor `/reports/{report}/pdf`. Kontrak menetapkan route, filter, bentuk data, paginasi, format, dan `x-roles`.

| Kondisi                                                          | Perilaku                                                                                                               |
| ---------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| Kasir meminta laporan keuangan/laba atau transaksi pengguna lain | Tolak di backend tanpa memuat data terbatas.                                                                           |
| Hasil menggabungkan lebih dari satu unit                         | Sertakan perincian per unit; jangan menyatukan transfer internal ke pendapatan/beban.                                  |
| Tidak ada data pada periode                                      | Kembalikan hasil kosong dengan total nol sesuai format kontrak, bukan error palsu.                                     |
| Filter tanggal atau rentang tidak valid                          | Tolak dengan respons validasi yang konsisten dengan kontrak.                                                           |
| Harga/modal saat ini berbeda dari snapshot historis              | Gunakan nilai historis tersimpan untuk laporan lama.                                                                   |
| Pembayaran piutang tampil bersama penjualan                      | Tetap pisahkan pembayaran dari nilai penjualan.                                                                        |
| PDF diminta tanpa izin                                           | Tolak sama seperti akses JSON; jangan bocorkan data melalui ekspor.                                                    |
| Proyeksi baca belum diperbarui                                   | Tampilkan konsistensi sesuai sumber/kontrak; jangan melaporkan transaksi belum diakui server sebagai sudah tersinkron. |

## Batas dan target kinerja

- Target resmi dashboard harian maksimal 5 detik dan ekspor PDF bulanan maksimal 15 detik ([Decision Log #8](../../decision-log.md)).
- Perangkat/browser, volume data benchmark, dan metodologi pengukuran disepakati setelah prototipe tersedia.
- Kebutuhan retensi, jadwal refresh model baca, dan mekanisme cache belum ditetapkan di sini; laporan harus tetap benar terhadap sumber transaksi.
