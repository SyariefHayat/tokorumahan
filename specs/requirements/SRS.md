# Software Requirements Specification (SRS)

## Sistem Manajemen Toko Rumahan

_Aplikasi penjualan, persediaan, bon pelanggan, kas, dan laporan untuk tiga unit usaha_

| Atribut       | Keterangan                                                      |
| ------------- | --------------------------------------------------------------- |
| Versi dokumen | 0.1 (Disetujui Pemilik)                                         |
| Tanggal       | 8 Desember 2026                                                 |
| Penyusun      | Syarief                                                         |
| Status        | Disetujui Pemilik pada 10 Desember 2026; keputusan terbuka tetap tercatat di bagian 9 |
| Standar acuan | ISO/IEC/IEEE 29148 (disesuaikan untuk skala usaha Rumahan)      |

## Daftar Isi

- [Kontrol Dokumen](#kontrol-dokumen)
  - [Riwayat Versi](#riwayat-versi)
  - [Persetujuan](#persetujuan)
- [1. Pendahuluan](#1-pendahuluan)
  - [1.1 Tujuan Dokumen](#11-tujuan-dokumen)
  - [1.2 Cakupan Proyek](#12-cakupan-proyek)
  - [1.3 Glosarium dan Definisi](#13-glosarium-dan-definisi)
  - [1.4 Konvensi Penulisan Kebutuhan](#14-konvensi-penulisan-kebutuhan)
- [2. Deskripsi Umum Sistem](#2-deskripsi-umum-sistem)
  - [2.1 Perspektif Produk](#21-perspektif-produk)
  - [2.2 Kelas Pengguna dan Hak Akses](#22-kelas-pengguna-dan-hak-akses)
  - [2.3 Lingkungan Operasional](#23-lingkungan-operasional)
  - [2.4 Asumsi dan Batasan](#24-asumsi-dan-batasan)
- [3. Spesifikasi Kebutuhan Fungsional](#3-spesifikasi-kebutuhan-fungsional)
  - [3.1 Modul Penjualan (SAL)](#31-modul-penjualan-sal)
  - [3.2 Modul Bon dan Pelanggan (CRD)](#32-modul-bon-dan-pelanggan-crd)
  - [3.3 Modul Produk dan Harga (PRD)](#33-modul-produk-dan-harga-prd)
  - [3.4 Modul Persediaan dan Kulakan (INV)](#34-modul-persediaan-dan-kulakan-inv)
  - [3.5 Modul Keuangan dan Kas (FIN)](#35-modul-keuangan-dan-kas-fin)
  - [3.6 Modul Operasional Harian (OPS)](#36-modul-operasional-harian-ops)
  - [3.7 Modul Pengguna dan Hak Akses (USR)](#37-modul-pengguna-dan-hak-akses-usr)
  - [3.8 Modul Dashboard dan Laporan (RPT)](#38-modul-dashboard-dan-laporan-rpt)
  - [3.9 Modul Offline dan Sinkronisasi (OFF)](#39-modul-offline-dan-sinkronisasi-off)
  - [3.10 Modul Audit dan Pengaturan (AUD)](#310-modul-audit-dan-pengaturan-aud)
  - [3.11 Spesifikasi Kasus Penggunaan](#311-spesifikasi-kasus-penggunaan)
- [4. Spesifikasi Kebutuhan Non-Fungsional](#4-spesifikasi-kebutuhan-non-fungsional)
  - [4.1 Kinerja dan Latensi](#41-kinerja-dan-latensi)
  - [4.2 Konsistensi dan Integritas Data](#42-konsistensi-dan-integritas-data)
  - [4.3 Durabilitas, Cadangan, dan Keandalan](#43-durabilitas-cadangan-dan-keandalan)
  - [4.4 Keamanan](#44-keamanan)
  - [4.5 Kapasitas dan Skalabilitas](#45-kapasitas-dan-skalabilitas)
  - [4.6 Kegunaan dan Aksesibilitas](#46-kegunaan-dan-aksesibilitas)
  - [4.7 Kompatibilitas](#47-kompatibilitas)
  - [4.8 Pemeliharaan](#48-pemeliharaan)
- [5. Antarmuka Eksternal](#5-antarmuka-eksternal)
- [6. Matriks Keterlacakan Kebutuhan (RTM)](#6-matriks-keterlacakan-kebutuhan-rtm)
- [7. Kriteria Penerimaan](#7-kriteria-penerimaan)
- [8. Daftar Periksa Validasi SRS](#8-daftar-periksa-validasi-srs)
- [9. Keputusan yang Masih Memerlukan Konfirmasi](#9-keputusan-yang-masih-memerlukan-konfirmasi)

---

## Kontrol Dokumen

### Riwayat Versi

| Versi | Tanggal          | Penulis | Perubahan                                                                                |
| ----- | ---------------- | ------- | ---------------------------------------------------------------------------------------- |
| 0.1   | 8 Desember 2026  | Syarief | Draf awal berdasarkan hasil wawancara dan analisis kebutuhan toko Rumahan.               |
| 0.1   | 10 Desember 2026 | Syarief | Penegasan sumber kanonis, hak akses, penyelarasan kebutuhan, dan persetujuan Pemilik.       |

### Persetujuan

Isi SRS v0.1 disetujui Pemilik pada 10 Desember 2026. Persetujuan ini tidak menutup keputusan yang masih tercatat pada bagian 9.

| Peran        | Nama                     | Tanda Tangan | Tanggal |
| ------------ | ------------------------ | ------------ | ------- |
| Pemilik Toko | Ibu Rini (pemilik usaha) |              | 10 Desember 2026 |
| Pengembang   | Syarief                  |              |         |

---

## 1. Pendahuluan

### 1.1 Tujuan Dokumen

Dokumen ini mendefinisikan kebutuhan fungsional dan non-fungsional Sistem Manajemen Toko Rumahan yang digunakan untuk mendukung operasional tiga unit usaha, yaitu toko sembako, penjualan air galon, dan penjualan LPG. Dokumen menjadi acuan bersama antara pemilik usaha dan pengembang untuk perancangan, implementasi, pengujian, serta penerimaan sistem. Setiap kebutuhan diberi ID unik agar dapat ditelusuri sampai ke kasus uji.

Dokumen `SRS.md` ini adalah sumber kebutuhan kanonis. Jika kebutuhan kelak dipecah menjadi dokumen per modul, dokumen pecahan merupakan hasil turunan; perubahan kebutuhan harus dicatat di sini terlebih dahulu dan pecahannya diselaraskan.

### 1.2 Cakupan Proyek

Sistem direncanakan sebagai aplikasi berbasis web responsif yang dapat digunakan melalui telepon Android maupun komputer/laptop. Sistem memusatkan pencatatan operasional dalam satu aplikasi, tetapi memisahkan persediaan, kas, penjualan, dan perhitungan keuntungan untuk setiap unit usaha.

#### Dalam cakupan (in-scope)

- Pengelolaan tiga unit usaha dalam satu dashboard dengan data operasional dan keuangan yang terpisah.
- Pengelolaan produk, kategori, satuan pembelian dan penjualan, harga jual, harga modal, serta riwayat perubahan harga.
- Pencatatan penjualan dengan keranjang multi-item, pencarian produk, dan perhitungan total otomatis.
- Pembayaran tunai, pembayaran sebagian tunai dan sebagian bon, serta transaksi bon.
- Pengelolaan profil pelanggan bon, beberapa catatan bon per pelanggan, pembayaran sebagian/lunas, dan sisa piutang.
- Pengelolaan stok, riwayat stok masuk/keluar, penyesuaian, barang rusak, stok minimum, dan daftar belanja kulakan manual.
- Pencatatan pengeluaran, penarikan untuk kebutuhan rumah tangga, saldo awal, penutupan harian, dan selisih kas.
- Pencatatan perpindahan dana antar unit usaha sebagai transfer internal.
- Dashboard dan laporan berdasarkan rentang tanggal, termasuk penjualan, penerimaan kas, piutang, stok, pengeluaran, dan keuntungan.
- Ekspor laporan ke PDF.
- Pengelolaan akun, PIN pengguna, hak akses pemilik dan kasir, serta riwayat aktivitas.
- Penyimpanan transaksi lokal ketika offline dan sinkronisasi otomatis ketika koneksi kembali tersedia.
- Pencadangan data otomatis.

#### Di luar cakupan (out-of-scope)

- Manajemen pemasok, profil pemasok, pemetaan pemasok per produk, dan perbandingan harga pemasok.
- Peramalan penjualan, prediksi stok habis, atau rekomendasi otomatis jumlah pembelian.
- Integrasi pembayaran otomatis dengan QRIS, transfer bank, EDC, atau payment gateway.
- Aplikasi pelanggan, program loyalitas, e-commerce, dan pemesanan daring.
- Pembukuan/akuntansi lengkap, penggajian, dan pengelolaan pajak formal.
- Pengelolaan multi-cabang atau konsolidasi beberapa toko yang berbeda lokasi.
- Pencetakan struk melalui printer khusus; sistem tidak mensyaratkan printer fisik.
- Pencatatan galon yang sedang dipinjam/dikuasai pelanggan.

### 1.3 Glosarium dan Definisi

| Istilah                   | Definisi                                                                                              |
| ------------------------- | ----------------------------------------------------------------------------------------------------- |
| POS                       | Point of Sale, sistem pencatatan transaksi penjualan.                                                 |
| Unit usaha                | Bagian usaha yang memiliki pencatatan penjualan, persediaan, kas, dan keuntungan tersendiri.          |
| Bon                       | Penjualan yang pembayarannya ditunda seluruhnya atau sebagian sehingga menimbulkan piutang pelanggan. |
| Piutang                   | Nilai bon yang belum dibayar pelanggan kepada usaha.                                                  |
| Pembayaran bon            | Penerimaan uang untuk mengurangi piutang dari transaksi bon sebelumnya; bukan penjualan baru.         |
| Kulakan                   | Pembelian barang untuk menambah persediaan usaha.                                                     |
| Stok minimum              | Batas kuantitas yang ditetapkan pemilik sebagai penanda stok rendah.                                  |
| Batch persediaan          | Kelompok stok yang diterima pada waktu dan harga modal tertentu.                                      |
| Harga modal               | Biaya perolehan barang yang digunakan sebagai dasar perhitungan harga pokok penjualan.                |
| FIFO                      | First In, First Out; stok dari batch yang lebih dahulu masuk dikeluarkan lebih dahulu.                |
| Penarikan rumah tangga    | Pengambilan uang/barang usaha untuk kebutuhan Rumahan atau pemilik, bukan biaya operasional.          |
| Transfer internal         | Pemindahan uang antarkas unit usaha yang bukan pendapatan atau pengeluaran usaha.                     |
| Selisih kas               | Perbedaan antara kas fisik hasil penghitungan dengan kas yang seharusnya menurut sistem.              |
| Mode offline              | Kondisi ketika perangkat tetap dapat mencatat transaksi tanpa koneksi internet.                       |
| Sinkronisasi              | Pengiriman data lokal ke penyimpanan pusat setelah koneksi tersedia kembali.                          |
| Idempoten                 | Pengiriman ulang data yang sama tidak menghasilkan transaksi ganda.                                   |
| Audit log                 | Catatan pelaku, waktu, dan perubahan atas aktivitas penting di sistem.                                |
| HARUS / SEBAIKNYA / DAPAT | Kata kunci kebutuhan: wajib, rekomendasi kuat, dan opsional.                                          |

### 1.4 Konvensi Penulisan Kebutuhan

Format pernyataan:

> **[ID]** Sistem **[HARUS/SEBAIKNYA/DAPAT]** [fungsi] ketika [pemicu/kondisi] dengan [batasan].

- **Skema ID:** `REQ-F-<MODUL>-<NNN>` untuk kebutuhan fungsional dan `REQ-NFR-<KATEGORI>-<NN>` untuk kebutuhan non-fungsional.
- **Prioritas:** Wajib (_Must_), Sebaiknya (_Should_), dan Dapat (_Could_).
- **Label "usulan":** nilai yang ditandai "usulan" merupakan target awal pengembang dan masih memerlukan persetujuan pemilik.

---

## 2. Deskripsi Umum Sistem

### 2.1 Perspektif Produk

Sistem merupakan aplikasi mandiri berbasis web untuk membantu pencatatan kegiatan tiga unit usaha Rumahan. Ketiga unit usaha ditampilkan dalam satu dashboard utama, tetapi setiap transaksi, stok, kas, pengeluaran, piutang, dan keuntungan harus selalu terhubung ke unit usaha yang tepat. Sistem menjadi sumber pencatatan utama untuk menggantikan pencatatan manual di buku, kalkulator, dan catatan telepon.

Data penting yang harus dipertahankan meliputi data produk, transaksi penjualan, detail pembayaran, piutang, penerimaan/pembelian stok, batch harga modal, pergerakan stok, pengeluaran, transfer internal, saldo kas, penutupan harian, serta log audit. Laporan merupakan data olahan yang dapat dibangun kembali dari data transaksi dan catatan keuangan.

### 2.2 Kelas Pengguna dan Hak Akses

Sistem memiliki dua peran utama. Pemilik merupakan pengambil keputusan dan pengelola utama. Kasir merupakan anggota Rumahan yang melayani pembeli dan mencatat transaksi. Jumlah pengguna dapat bertambah sesuai kebutuhan Rumahan; setiap orang menggunakan identitas dan PIN masing-masing.

| Peran           | Tanggung jawab                                                                                                                                                                                                                      |
| --------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Pemilik (Owner) | Mengelola produk, harga, stok, kulakan, pengguna dan PIN; melihat dashboard dan seluruh laporan; mencatat atau mengawasi keuangan; melakukan pembukaan dan penutupan harian; melihat audit log.                                     |
| Kasir           | Mencatat penjualan, pembayaran tunai dan bon, pembayaran piutang, pengeluaran operasional, serta koreksi transaksi dengan jejak perubahan; melihat harga dan stok; melihat transaksi sendiri. Penarikan rumah tangga dan transfer kas hanya dilakukan Pemilik. |

#### Matriks hak akses

Keterangan: ✓ = diizinkan; — = tidak diizinkan.

| Izin                                            | Pemilik | Kasir |
| ----------------------------------------------- | :-----: | :---: |
| Melihat produk, harga, dan stok                 |    ✓    |   ✓   |
| Menambah/mengubah/menonaktifkan produk          |    ✓    |   —   |
| Mengubah harga jual dan harga modal             |    ✓    |   —   |
| Mencatat pembelian/kulakan dan batch modal      |    ✓    |   —   |
| Menyesuaikan stok dan mencatat barang rusak     |    ✓    |   —   |
| Membuat transaksi penjualan                     |    ✓    |   ✓   |
| Mencatat bon dan pembayaran bon                 |    ✓    |   ✓   |
| Melihat transaksi sendiri                       |    ✓    |   ✓   |
| Melihat seluruh transaksi                       |    ✓    |   —   |
| Mengoreksi transaksi dengan jejak perubahan     |    ✓    |   ✓   |
| Menghapus permanen transaksi                    |    —    |   —   |
| Mencatat pengeluaran operasional                |    ✓    |   ✓   |
| Mencatat penarikan rumah tangga                  |    ✓    |   —   |
| Melihat laporan keuangan dan keuntungan         |    ✓    |   —   |
| Melihat dashboard operasional terbatas          |    ✓    |   ✓   |
| Membuat/mengatur PIN pengguna                   |    ✓    |   —   |
| Menutup operasional harian                      |    ✓    |   —   |
| Melihat log audit lengkap                       |    ✓    |   —   |

### 2.3 Lingkungan Operasional

Sistem berbasis web responsif dan digunakan melalui telepon Android maupun komputer/laptop. Perangkat dapat dipakai bergantian oleh anggota Rumahan. Setiap pengguna tetap harus masuk menggunakan identitas dan PIN pribadi sehingga aktivitas dapat ditelusuri meskipun perangkat dipinjam. Data tersimpan pada penyimpanan pusat dan disinkronkan antarperangkat. Ketika internet terputus, perangkat yang telah memuat data operasional yang diperlukan harus dapat menyimpan transaksi lokal dan mengirimkannya kembali setelah koneksi pulih.

### 2.4 Asumsi dan Batasan

#### Asumsi

| ID   | Asumsi                                                                                                                                                                                                                             |
| ---- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| A-01 | Tiga unit usaha yang dikelola dalam aplikasi adalah toko sembako, air galon, dan LPG 3 kg.                                                                                                                                         |
| A-02 | Setiap unit usaha memiliki saldo kas dan persediaan yang dipisahkan.                                                                                                                                                               |
| A-03 | Pengguna sistem adalah pemilik dan anggota Rumahan yang bertugas sebagai kasir; tidak terdapat jadwal shift formal.                                                                                                                |
| A-04 | Pembayaran pelanggan saat ini menggunakan uang tunai atau bon. QRIS, transfer, dan dompet digital belum menjadi metode pembayaran operasional.                                                                                     |
| A-05 | Pemilik menentukan harga jual, harga modal, jumlah kulakan, dan batas stok minimum.                                                                                                                                                |
| A-06 | Daftar belanja kulakan dibuat secara manual oleh pemilik; sistem tidak meramalkan kebutuhan pembelian.                                                                                                                             |
| A-07 | Untuk produk dengan perubahan harga modal, stok batch lama dijual lebih dahulu dan menggunakan harga jual yang berlaku untuk batch tersebut.                                                                                       |
| A-08 | Beras dapat dibeli per karung 50 kg dan dijual per kilogram; sistem perlu mendukung konversi satuan yang ditetapkan pada produk.                                                                                                   |
| A-09 | Galon yang diterima dari pelanggan saat pertukaran menjadi milik usaha dan digunakan kembali untuk pertukaran dengan depot. Sistem memantau jumlah galon siap jual secara sederhana, tanpa melacak galon yang berada di pelanggan. |
| A-10 | LPG dipantau sebagai jumlah tabung siap jual; pertukaran tabung kosong dengan agen tidak memerlukan pencatatan aset tabung kosong secara terpisah.                                                                                 |
| A-11 | Nilai uang ditampilkan dalam Rupiah tanpa pecahan desimal dan waktu menggunakan zona WIB.                                                                                                                                          |
| A-12 | Koneksi internet biasanya tersedia, tetapi sistem tetap harus mendukung pencatatan penjualan saat offline.                                                                                                                         |

#### Batasan

- Sistem harus mudah digunakan pada layar ponsel dengan tombol besar dan langkah operasional yang minimal.
- Perubahan harga, penambahan/penghapusan produk, penyesuaian stok, pencatatan kulakan, dan pencatatan barang rusak hanya dilakukan pemilik.
- Kasir tidak boleh menghapus transaksi. Koreksi harus mempertahankan nilai sebelum dan sesudah perubahan.
- Sistem tidak mengelola data pemasok dan tidak membandingkan harga pemasok.
- Sistem tidak menyediakan pencetakan struk fisik dan tidak memerlukan foto produk.
- Laporan yang dapat diunduh disediakan dalam format PDF.
- Setiap data transaksi harus terikat pada salah satu unit usaha dan tidak boleh tercampur dalam perhitungan kas maupun keuntungan.

---

## 3. Spesifikasi Kebutuhan Fungsional

Kebutuhan berikut diturunkan dari proses penjualan, bon, persediaan, keuangan, operasional harian, pemantauan usaha, dan pengelolaan pengguna yang disampaikan dalam wawancara.

### 3.1 Modul Penjualan (SAL)

| ID              | Pernyataan Kebutuhan                                                                                                                                        | Prioritas |
| --------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-SAL-001` | Sistem **HARUS** menampilkan pilihan unit usaha sebelum kasir memulai transaksi dan mengikat transaksi ke satu unit usaha yang dipilih.                     | Wajib     |
| `REQ-F-SAL-002` | Sistem **HARUS** menyediakan pencarian produk berdasarkan nama dan kategori serta menampilkan harga jual dan ketersediaan stok.                             | Wajib     |
| `REQ-F-SAL-003` | Sistem **SEBAIKNYA** menyediakan pemindaian barcode menggunakan kamera perangkat yang mendukung fitur tersebut.                                             | Sebaiknya |
| `REQ-F-SAL-004` | Sistem **HARUS** mengizinkan kasir menambahkan beberapa produk ke keranjang dalam satu transaksi.                                                           | Wajib     |
| `REQ-F-SAL-005` | Sistem **HARUS** mengizinkan kasir mengubah kuantitas atau menghapus item dari keranjang sebelum transaksi dikonfirmasi.                                    | Wajib     |
| `REQ-F-SAL-006` | Sistem **HARUS** menghitung subtotal dan total transaksi secara otomatis berdasarkan kuantitas dan harga jual yang berlaku.                                 | Wajib     |
| `REQ-F-SAL-007` | Sistem **HARUS** menampilkan harga satuan, kuantitas, subtotal per item, dan total transaksi sebelum pembayaran dikonfirmasi.                               | Wajib     |
| `REQ-F-SAL-008` | Sistem **HARUS** menerapkan harga jual yang tersimpan pada batch persediaan yang dikeluarkan dan tidak mengubah harga transaksi yang telah tersimpan.       | Wajib     |
| `REQ-F-SAL-009` | Sistem **HARUS** menyediakan pembayaran tunai, pembayaran bon, dan kombinasi pembayaran sebagian tunai dengan sisa bon.                                     | Wajib     |
| `REQ-F-SAL-010` | Sistem **HARUS** menghitung kembalian apabila uang tunai yang diterima melebihi bagian pembayaran tunai yang harus dibayar.                                 | Wajib     |
| `REQ-F-SAL-011` | Sistem **HARUS** menolak konfirmasi pembayaran tunai apabila jumlah uang yang diterima kurang dari jumlah tunai yang harus dibayar.                         | Wajib     |
| `REQ-F-SAL-012` | Sistem **HARUS** menyimpan detail item, kuantitas, harga saat transaksi, unit usaha, kasir, waktu, total, dan rincian pembayaran.                           | Wajib     |
| `REQ-F-SAL-013` | Sistem **HARUS** mengurangi stok saat transaksi dikonfirmasi, termasuk bagian transaksi yang belum dibayar dan menjadi bon.                                 | Wajib     |
| `REQ-F-SAL-014` | Sistem **HARUS** membuat nomor transaksi unik dan mencegah penyimpanan transaksi yang sama lebih dari satu kali akibat ketukan ganda atau pengiriman ulang. | Wajib     |
| `REQ-F-SAL-015` | Sistem **HARUS** menampilkan ringkasan transaksi setelah berhasil, meliputi total, item, uang tunai diterima, sisa bon, dan kembalian jika ada.             | Wajib     |
| `REQ-F-SAL-016` | Sistem **HARUS** mengizinkan pembatalan transaksi dengan alasan dan mengembalikan stok sesuai item yang dibatalkan.                                         | Wajib     |
| `REQ-F-SAL-017` | Sistem **HARUS** menyimpan pembatalan sebagai catatan yang terhubung dengan transaksi asal dan tidak menghapus riwayat transaksi.                           | Wajib     |
| `REQ-F-SAL-018` | Sistem **TIDAK BOLEH** menerapkan diskon pada transaksi karena kebijakan harga yang disampaikan adalah harga tetap untuk semua pelanggan.                   | Wajib     |
| `REQ-F-SAL-019` | Sistem **HARUS** menyimpan identitas pengguna yang melakukan transaksi meskipun pengguna menggunakan perangkat milik anggota Rumahan lain.                  | Wajib     |
| `REQ-F-SAL-020` | Sistem **HARUS** mengizinkan kasir mengoreksi transaksi sesuai hak akses dan mencatat nilai sebelum/sesudah, waktu, serta pengguna yang melakukan koreksi.  | Wajib     |

### 3.2 Modul Bon dan Pelanggan (CRD)

| ID              | Pernyataan Kebutuhan                                                                                                                                           | Prioritas |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-CRD-001` | Sistem **HARUS** menyediakan data pelanggan bon yang sekurang-kurangnya memuat nama pelanggan dan dapat memuat nomor telepon serta alamat/keterangan tambahan. | Wajib     |
| `REQ-F-CRD-002` | Sistem **HARUS** mengizinkan kasir mencari pelanggan bon sebelum menambahkan bon baru.                                                                         | Wajib     |
| `REQ-F-CRD-003` | Sistem **HARUS** menampilkan total piutang dan riwayat bon pelanggan sebelum kasir menyelesaikan transaksi bon baru.                                           | Wajib     |
| `REQ-F-CRD-004` | Sistem **HARUS** mengizinkan satu pelanggan memiliki lebih dari satu transaksi bon yang belum lunas.                                                           | Wajib     |
| `REQ-F-CRD-005` | Sistem **HARUS** menyimpan transaksi bon per transaksi penjualan, bukan menggabungkan seluruh bon menjadi satu catatan tanpa rincian.                          | Wajib     |
| `REQ-F-CRD-006` | Sistem **HARUS** menghitung sisa bon secara otomatis setelah pembayaran sebagian atau pelunasan.                                                               | Wajib     |
| `REQ-F-CRD-007` | Sistem **HARUS** mengizinkan pelanggan membayar bon sebagian maupun lunas tanpa mewajibkan tanggal jatuh tempo tetap.                                          | Wajib     |
| `REQ-F-CRD-008` | Sistem **HARUS** mencatat pembayaran bon sebagai penerimaan piutang dan bukan sebagai penjualan baru.                                                          | Wajib     |
| `REQ-F-CRD-009` | Sistem **HARUS** mengizinkan pembayaran bon lama dicatat terpisah dari transaksi pembelian baru yang dilakukan pelanggan pada kunjungan yang sama.             | Wajib     |
| `REQ-F-CRD-010` | Sistem **HARUS** menampilkan daftar piutang keseluruhan dan daftar piutang per pelanggan untuk unit usaha terkait.                                             | Wajib     |
| `REQ-F-CRD-011` | Sistem **HARUS** mengikat bon ke unit usaha asal sehingga pembayaran bon masuk ke kas unit usaha yang benar.                                                   | Wajib     |
| `REQ-F-CRD-012` | Sistem **HARUS** menyediakan riwayat perubahan saldo piutang dan pembayaran yang dapat ditelusuri.                                                             | Wajib     |

### 3.3 Modul Produk dan Harga (PRD)

| ID              | Pernyataan Kebutuhan                                                                                                                                                                    | Prioritas |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-PRD-001` | Sistem **HARUS** mengizinkan Pemilik menambah produk dengan nama, kategori, unit usaha, satuan pembelian, satuan penjualan, faktor konversi, harga modal, harga jual, dan stok minimum. | Wajib     |
| `REQ-F-PRD-002` | Sistem **HARUS** mengizinkan Pemilik mengubah detail produk dan menonaktifkan produk yang tidak lagi dijual.                                                                            | Wajib     |
| `REQ-F-PRD-003` | Sistem **HARUS** membatasi perubahan harga jual dan harga modal hanya kepada Pemilik.                                                                                                   | Wajib     |
| `REQ-F-PRD-004` | Sistem **HARUS** menyimpan riwayat perubahan harga beserta waktu dan pengguna yang mengubahnya.                                                                                         | Wajib     |
| `REQ-F-PRD-005` | Sistem **HARUS** mendukung satuan pembelian yang berbeda dari satuan penjualan melalui faktor konversi yang ditentukan Pemilik.                                                         | Wajib     |
| `REQ-F-PRD-006` | Sistem **HARUS** mendukung produk yang dibeli per karung 50 kg dan dijual per kilogram dengan konversi stok yang sesuai.                                                                | Wajib     |
| `REQ-F-PRD-007` | Sistem **HARUS** memisahkan produk dan persediaan berdasarkan unit usaha sembako, air galon, dan LPG.                                                                                   | Wajib     |
| `REQ-F-PRD-008` | Sistem **HARUS** menolak kode/nama identifikasi produk yang duplikat dalam unit usaha yang sama apabila identifikasi tersebut digunakan.                                                | Wajib     |
| `REQ-F-PRD-009` | Sistem **HARUS** mempertahankan data produk yang telah memiliki riwayat transaksi dan hanya mengizinkan penonaktifan, bukan penghapusan permanen.                                       | Wajib     |
| `REQ-F-PRD-010` | Sistem **HARUS** menampilkan harga produk kepada kasir agar kasir tidak perlu menghubungi Pemilik untuk menanyakan harga.                                                               | Wajib     |
| `REQ-F-PRD-011` | Sistem **DAPAT** menyediakan impor data produk awal dari berkas CSV pada tahap implementasi.                                                                                            | Dapat     |

### 3.4 Modul Persediaan dan Kulakan (INV)

| ID              | Pernyataan Kebutuhan                                                                                                                                                                                | Prioritas |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-INV-001` | Sistem **HARUS** menampilkan jumlah stok setiap produk untuk masing-masing unit usaha.                                                                                                              | Wajib     |
| `REQ-F-INV-002` | Sistem **HARUS** mengizinkan Pemilik mencatat pembelian/ kulakan yang memuat tanggal, produk, kuantitas, satuan, harga modal, dan unit usaha.                                                       | Wajib     |
| `REQ-F-INV-003` | Sistem **HARUS** menambah stok ketika pembelian/kulakan disimpan dan mencatat pergerakan stok masuk.                                                                                                | Wajib     |
| `REQ-F-INV-004` | Sistem **HARUS** menyimpan setiap penerimaan barang sebagai batch dengan kuantitas dan harga modal pada saat pembelian.                                                                             | Wajib     |
| `REQ-F-INV-005` | Sistem **HARUS** mengeluarkan stok dari batch yang lebih dahulu masuk sebelum menggunakan batch yang lebih baru (FIFO), sesuai kebijakan penjualan stok lama terlebih dahulu.                       | Wajib     |
| `REQ-F-INV-006` | Sistem **HARUS** mempertahankan harga jual yang berlaku untuk batch lama dan memungkinkan harga jual batch baru berbeda ketika harga modal berubah.                                                 | Wajib     |
| `REQ-F-INV-007` | Sistem **HARUS** mengizinkan Pemilik melakukan penyesuaian stok dengan alasan wajib dan mencatat waktu serta pelakunya.                                                                             | Wajib     |
| `REQ-F-INV-008` | Sistem **HARUS** mengizinkan Pemilik mencatat barang rusak/hilang sehingga kuantitas stok berkurang dan riwayatnya tersimpan.                                                                       | Wajib     |
| `REQ-F-INV-009` | Sistem **HARUS** menyimpan riwayat pergerakan stok yang meliputi pembelian, penjualan, pembatalan, penyesuaian, dan barang rusak.                                                                   | Wajib     |
| `REQ-F-INV-010` | Sistem **HARUS** menandai produk yang mencapai atau berada di bawah batas stok minimum yang ditetapkan Pemilik.                                                                                     | Wajib     |
| `REQ-F-INV-011` | Sistem **HARUS** menyediakan daftar produk dengan stok rendah dan stok habis untuk membantu Pemilik menyusun kulakan.                                                                               | Wajib     |
| `REQ-F-INV-012` | Sistem **HARUS** mengizinkan Pemilik membuat dan mengubah daftar belanja kulakan secara manual.                                                                                                     | Wajib     |
| `REQ-F-INV-013` | Sistem **TIDAK BOLEH** membuat prediksi otomatis atau menentukan jumlah pembelian yang direkomendasikan berdasarkan riwayat penjualan.                                                              | Wajib     |
| `REQ-F-INV-014` | Sistem **HARUS** menyediakan riwayat pembelian dan riwayat perubahan harga modal per produk.                                                                                                        | Wajib     |
| `REQ-F-INV-015` | Sistem **HARUS** membatasi pengelolaan produk, harga, kulakan, penyesuaian stok, dan pencatatan barang rusak kepada Pemilik.                                                                        | Wajib     |
| `REQ-F-INV-016` | Sistem **HARUS** menampilkan notifikasi stok habis; daftar stok rendah tetap tersedia pada halaman persediaan.                                                                                      | Wajib     |
| `REQ-F-INV-017` | Sistem **HARUS** memisahkan stok galon siap jual dan stok LPG siap jual dari stok barang sembako, tanpa mewajibkan pelacakan galon yang berada di pelanggan atau tabung kosong LPG secara terpisah. | Wajib     |

### 3.5 Modul Keuangan dan Kas (FIN)

| ID              | Pernyataan Kebutuhan                                                                                                                                   | Prioritas |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ | --------- |
| `REQ-F-FIN-001` | Sistem **HARUS** menyediakan saldo kas terpisah untuk setiap unit usaha.                                                                               | Wajib     |
| `REQ-F-FIN-002` | Sistem **HARUS** mengizinkan Pemilik memasukkan saldo awal operasional setiap unit usaha; nilai saldo awal dapat berbeda setiap hari.                  | Wajib     |
| `REQ-F-FIN-003` | Sistem **HARUS** memperhitungkan saldo kas sebelumnya sebagai dana tersedia, sedangkan nilai saldo awal hari berjalan ditetapkan oleh Pemilik.         | Wajib     |
| `REQ-F-FIN-004` | Sistem **HARUS** mencatat penerimaan uang tunai dari penjualan ke kas unit usaha yang sesuai.                                                          | Wajib     |
| `REQ-F-FIN-005` | Sistem **HARUS** mencatat pembayaran bon sebagai penerimaan kas/piutang pada unit usaha asal bon.                                                      | Wajib     |
| `REQ-F-FIN-006` | Sistem **HARUS** mengizinkan Pemilik dan Kasir mencatat pengeluaran operasional dengan jumlah, tanggal, unit usaha, dan alasan/keterangan bebas.                                  | Wajib     |
| `REQ-F-FIN-007` | Sistem **HARUS** menyediakan pencatatan penarikan uang untuk kebutuhan rumah tangga dengan jumlah, tanggal, dan unit usaha asal.                       | Wajib     |
| `REQ-F-FIN-008` | Sistem **HARUS** membedakan pengeluaran operasional, penarikan rumah tangga, dan pembelian persediaan agar laporan keuangan tidak mencampur ketiganya. | Wajib     |
| `REQ-F-FIN-009` | Sistem **HARUS** menyediakan pencatatan transfer dana antarunit usaha dengan unit asal, unit tujuan, jumlah, tanggal, dan keterangan.                  | Wajib     |
| `REQ-F-FIN-010` | Sistem **HARUS** memperlakukan transfer internal sebagai perpindahan saldo, bukan pendapatan atau pengeluaran gabungan usaha.                          | Wajib     |
| `REQ-F-FIN-011` | Sistem **HARUS** mengizinkan pencatatan selisih kas dengan alasan/keterangan tanpa otomatis menggolongkannya sebagai pengeluaran operasional.          | Wajib     |
| `REQ-F-FIN-012` | Sistem **HARUS** menampilkan saldo kas sistem, penerimaan, pengeluaran, penarikan rumah tangga, transfer, dan selisih kas per unit usaha.              | Wajib     |
| `REQ-F-FIN-013` | Sistem **HARUS** mencatat setiap transaksi keuangan dengan pengguna, waktu, unit usaha, dan jenis aktivitas.                                           | Wajib     |
| `REQ-F-FIN-014` | Sistem **HARUS** memberikan notifikasi ketika pengeluaran baru dicatat.                                                                                | Wajib     |
| `REQ-F-FIN-015` | Sistem **HARUS** memastikan penjualan bon tidak dihitung sebagai penerimaan kas sampai pelanggan melakukan pembayaran.                                 | Wajib     |

### 3.6 Modul Operasional Harian (OPS)

| ID              | Pernyataan Kebutuhan                                                                                                                                             | Prioritas |
| --------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-OPS-001` | Sistem **HARUS** mengizinkan Pemilik membuka operasional harian untuk masing-masing unit usaha.                                                                  | Wajib     |
| `REQ-F-OPS-002` | Sistem **HARUS** menyimpan waktu pembukaan, pengguna yang membuka, dan saldo awal setiap unit usaha.                                                             | Wajib     |
| `REQ-F-OPS-003` | Sistem **HARUS** mengizinkan Pemilik menutup operasional harian untuk masing-masing unit usaha.                                                                  | Wajib     |
| `REQ-F-OPS-004` | Sistem **HARUS** meminta penghitungan kas fisik secara terpisah untuk setiap unit usaha pada saat penutupan harian.                                              | Wajib     |
| `REQ-F-OPS-005` | Sistem **HARUS** menghitung kas yang seharusnya berdasarkan saldo awal, penerimaan tunai, pembayaran bon, pengeluaran, penarikan rumah tangga, dan transfer kas. | Wajib     |
| `REQ-F-OPS-006` | Sistem **HARUS** membandingkan kas fisik dengan kas yang seharusnya dan menyimpan nilai selisihnya.                                                              | Wajib     |
| `REQ-F-OPS-007` | Sistem **HARUS** meminta alasan ketika terdapat selisih kas dan menyimpan keterangan tersebut.                                                                   | Wajib     |
| `REQ-F-OPS-008` | Sistem **HARUS** menampilkan ringkasan transaksi, kas, bon, pengeluaran, dan stok sebelum Pemilik mengonfirmasi penutupan.                                       | Wajib     |
| `REQ-F-OPS-009` | Sistem **HARUS** mengizinkan Pemilik menandai hari tidak beroperasi tanpa membuat transaksi penjualan.                                                           | Wajib     |
| `REQ-F-OPS-010` | Sistem **HARUS** mempertahankan riwayat penutupan harian dan tidak menghapus data operasional yang telah ditutup.                                                | Wajib     |
| `REQ-F-OPS-011` | Sistem **HARUS** mengizinkan koreksi data hari sebelumnya oleh pengguna berwenang dengan menyimpan nilai lama, nilai baru, waktu, pengguna, dan alasan koreksi.  | Wajib     |
| `REQ-F-OPS-012` | Sistem **TIDAK BOLEH** menerapkan konsep shift kasir tetap karena anggota Rumahan melayani pelanggan secara bergantian tanpa jadwal shift formal.                | Wajib     |

### 3.7 Modul Pengguna dan Hak Akses (USR)

| ID              | Pernyataan Kebutuhan                                                                                                           | Prioritas |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------ | --------- |
| `REQ-F-USR-001` | Sistem **HARUS** menyediakan akun unik untuk setiap anggota Rumahan yang menggunakan sistem.                                   | Wajib     |
| `REQ-F-USR-002` | Sistem **HARUS** mengautentikasi pengguna menggunakan identitas pengguna dan PIN pribadi.                                      | Wajib     |
| `REQ-F-USR-003` | Sistem **HARUS** mengizinkan Pemilik membuat pengguna dan menetapkan PIN awal masing-masing pengguna.                          | Wajib     |
| `REQ-F-USR-004` | Sistem **HARUS** membatasi pengaturan ulang PIN hanya kepada Pemilik.                                                          | Wajib     |
| `REQ-F-USR-005` | Sistem **HARUS** menerapkan hak akses Pemilik dan Kasir sesuai matriks pada Bagian 2.2.                                        | Wajib     |
| `REQ-F-USR-006` | Sistem **HARUS** mengunci sesi pengguna secara otomatis setelah 5 menit tanpa aktivitas.                                       | Wajib     |
| `REQ-F-USR-007` | Sistem **HARUS** meminta autentikasi ulang setelah sesi terkunci.                                                              | Wajib     |
| `REQ-F-USR-008` | Sistem **HARUS** mencatat identitas pengguna pada transaksi dan aktivitas penting, bukan hanya identitas perangkat.            | Wajib     |
| `REQ-F-USR-009` | Sistem **HARUS** mengizinkan pengguna masuk dari perangkat berbeda dengan akun yang sama dan menampilkan data yang tersinkron. | Wajib     |
| `REQ-F-USR-010` | Sistem **HARUS** menyediakan riwayat aktivitas pengguna yang dapat diperiksa Pemilik.                                          | Wajib     |
| `REQ-F-USR-011` | Sistem **HARUS** menolak akses ke fungsi yang tidak diizinkan dan menampilkan pesan yang dapat dipahami pengguna.              | Wajib     |

### 3.8 Modul Dashboard dan Laporan (RPT)

| ID              | Pernyataan Kebutuhan                                                                                                                                   | Prioritas |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ | --------- |
| `REQ-F-RPT-001` | Sistem **HARUS** menyediakan satu dashboard utama yang menampilkan ringkasan tiga unit usaha secara terpisah.                                          | Wajib     |
| `REQ-F-RPT-002` | Sistem **HARUS** menampilkan ringkasan penjualan harian dan bulanan berdasarkan rentang tanggal yang dipilih.                                          | Wajib     |
| `REQ-F-RPT-003` | Sistem **HARUS** membedakan nilai penjualan, uang tunai yang diterima, pembayaran bon, dan pembayaran piutang.                                         | Wajib     |
| `REQ-F-RPT-004` | Sistem **HARUS** menampilkan jumlah dan nilai barang terjual per produk pada rentang tanggal yang dipilih.                                             | Wajib     |
| `REQ-F-RPT-005` | Sistem **HARUS** menampilkan laporan keuntungan per produk, transaksi, hari, bulan, dan unit usaha.                                                    | Wajib     |
| `REQ-F-RPT-006` | Sistem **HARUS** menghitung harga pokok penjualan berdasarkan harga modal batch persediaan yang benar-benar dikeluarkan.                               | Wajib     |
| `REQ-F-RPT-007` | Sistem **HARUS** menampilkan daftar pelanggan dengan piutang, total sisa bon, dan riwayat pembayaran.                                                  | Wajib     |
| `REQ-F-RPT-008` | Sistem **HARUS** menampilkan saldo kas, penerimaan, pengeluaran, penarikan rumah tangga, transfer internal, dan selisih kas per unit usaha.            | Wajib     |
| `REQ-F-RPT-009` | Sistem **HARUS** menampilkan stok tersedia, stok rendah, stok habis, riwayat stok masuk/keluar, dan riwayat kulakan.                                   | Wajib     |
| `REQ-F-RPT-010` | Sistem **HARUS** menyediakan pencarian riwayat transaksi berdasarkan tanggal, produk, pelanggan, dan nomor transaksi.                                  | Wajib     |
| `REQ-F-RPT-011` | Sistem **HARUS** mengizinkan Pemilik memilih rentang tanggal laporan secara bebas.                                                                     | Wajib     |
| `REQ-F-RPT-012` | Sistem **HARUS** membatasi laporan keuntungan dan ringkasan keuangan hanya kepada Pemilik.                                                             | Wajib     |
| `REQ-F-RPT-013` | Sistem **HARUS** membatasi Kasir pada tampilan harga, stok yang diperlukan untuk penjualan, dan transaksi miliknya sendiri.                            | Wajib     |
| `REQ-F-RPT-014` | Sistem **HARUS** menyediakan ekspor laporan ke format PDF.                                                                                             | Wajib     |
| `REQ-F-RPT-015` | Sistem **HARUS** menyediakan riwayat aktivitas kasir yang memuat transaksi, barang terjual, bon, pengeluaran yang dicatat, dan koreksi.                | Wajib     |
| `REQ-F-RPT-016` | Sistem **HARUS** menyediakan ringkasan keuntungan terpisah untuk masing-masing unit usaha dan total gabungan yang tidak mencampur saldo kas antarunit. | Wajib     |

### 3.9 Modul Offline dan Sinkronisasi (OFF)

| ID              | Pernyataan Kebutuhan                                                                                                                                                                                                            | Prioritas |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-OFF-001` | Sistem **HARUS** tetap mengizinkan kasir mencatat transaksi penjualan ketika koneksi internet terputus.                                                                                                                         | Wajib     |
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

### 3.10 Modul Audit dan Pengaturan (AUD)

| ID              | Pernyataan Kebutuhan                                                                                                                                                                                       | Prioritas |
| --------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-AUD-001` | Sistem **HARUS** mencatat log audit untuk perubahan harga, perubahan stok, kulakan, barang rusak, koreksi transaksi, pembatalan, pengeluaran, transfer internal, perubahan pengguna, dan penutupan harian. | Wajib     |
| `REQ-F-AUD-002` | Log audit **HARUS** memuat pengguna, waktu, jenis aktivitas, data yang terpengaruh, serta nilai sebelum dan sesudah jika terjadi perubahan.                                                                | Wajib     |
| `REQ-F-AUD-003` | Sistem **TIDAK BOLEH** mengizinkan pengguna biasa mengubah atau menghapus log audit.                                                                                                                       | Wajib     |
| `REQ-F-AUD-004` | Sistem **HARUS** menyediakan pengaturan nama unit usaha dan identitas dasar usaha kepada Pemilik.                                                                                                          | Wajib     |
| `REQ-F-AUD-005` | Sistem **HARUS** menyediakan pengaturan batas stok minimum per produk kepada Pemilik.                                                                                                                      | Wajib     |
| `REQ-F-AUD-006` | Sistem **HARUS** menampilkan tanggal dan waktu dalam zona WIB serta nilai uang dalam Rupiah.                                                                                                               | Wajib     |

### 3.11 Spesifikasi Kasus Penggunaan

#### UC-SAL-001: Membuat Penjualan Tunai atau Bon

| Elemen        | Uraian                                                                                                                                       |
| ------------- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| Aktor utama   | Kasir                                                                                                                                        |
| Pra-kondisi   | Kasir telah masuk menggunakan PIN dan memilih unit usaha yang benar. Produk yang dijual tersedia pada katalog.                               |
| Pasca-kondisi | Transaksi tersimpan dengan nomor unik, stok berkurang, penerimaan tunai tercatat pada kas unit usaha, dan sisa bon tercatat sebagai piutang. |

**Alur utama**

1. Kasir memilih unit usaha.
2. Kasir mencari produk berdasarkan nama/kategori atau memindai barcode jika tersedia.
3. Kasir memasukkan kuantitas dan menambahkan item ke keranjang.
4. Sistem menghitung total.
5. Kasir memilih tunai, bon, atau kombinasi tunai dan bon.
6. Jika bon, kasir memilih pelanggan dan memeriksa riwayat piutang.
7. Kasir memasukkan uang tunai yang diterima jika ada.
8. Sistem menampilkan sisa bon dan/atau kembalian.
9. Kasir mengonfirmasi.
10. Sistem menyimpan transaksi dan mengurangi stok.

**Alur pengecualian**

- **E1.** Produk tidak ditemukan: sistem menampilkan pesan.
- **E2.** Stok tidak cukup: sistem menampilkan stok yang tersedia dan menolak kuantitas yang melebihi stok.
- **E3.** Pelanggan bon belum dipilih: sistem meminta pemilihan pelanggan.
- **E4.** Penyimpanan gagal: sistem tidak menampilkan status berhasil dan mempertahankan data keranjang.

#### UC-CRD-001: Mencatat Pembayaran Bon

| Elemen        | Uraian                                                               |
| ------------- | -------------------------------------------------------------------- |
| Aktor utama   | Kasir                                                                |
| Pra-kondisi   | Pelanggan telah memiliki bon yang belum lunas.                       |
| Pasca-kondisi | Pembayaran tercatat sebagai pelunasan piutang, bukan penjualan baru. |

**Alur utama**

1. Kasir memilih unit usaha dan mencari pelanggan.
2. Sistem menampilkan daftar bon dan total piutang.
3. Kasir memilih bon yang dibayar atau memasukkan pembayaran sesuai pencatatan yang berlaku.
4. Kasir memasukkan jumlah uang yang diterima.
5. Sistem menghitung sisa piutang.
6. Kasir mengonfirmasi pembayaran.
7. Sistem mencatat penerimaan kas dan memperbarui saldo piutang.

**Alur pengecualian**

- **E1.** Jumlah pembayaran melebihi sisa piutang: sistem meminta konfirmasi/koreksi dan tidak boleh menghasilkan saldo piutang negatif.
- **E2.** Penyimpanan gagal: pembayaran tidak ditandai berhasil.

#### UC-OPS-001: Menutup Operasional Harian

| Elemen        | Uraian                                                        |
| ------------- | ------------------------------------------------------------- |
| Aktor utama   | Pemilik                                                       |
| Pra-kondisi   | Pemilik telah masuk dan unit usaha yang akan ditutup dipilih. |
| Pasca-kondisi | Penutupan harian tersimpan dan dapat digunakan dalam laporan. |

**Alur utama**

1. Pemilik memilih penutupan unit usaha.
2. Sistem menampilkan penjualan, pembayaran tunai, pembayaran bon, pengeluaran, penarikan rumah tangga, transfer, dan saldo sistem.
3. Pemilik menghitung kas fisik.
4. Pemilik memasukkan jumlah kas fisik.
5. Sistem menghitung selisih.
6. Jika ada selisih, Pemilik memasukkan alasan.
7. Pemilik meninjau ringkasan dan mengonfirmasi penutupan.

**Alur pengecualian**

- **E1.** Data belum tersinkron: sistem memberi peringatan dan menampilkan jumlah transaksi tertunda.
- **E2.** Kas fisik berbeda: sistem menyimpan selisih dan meminta alasan.
- **E3.** Penutupan dibatalkan: operasional tetap terbuka.

#### UC-OFF-001: Penjualan Offline dan Sinkronisasi

| Elemen        | Uraian                                                                                         |
| ------------- | ---------------------------------------------------------------------------------------------- |
| Aktor utama   | Kasir                                                                                          |
| Pra-kondisi   | Kasir telah masuk dan perangkat memiliki data produk serta data operasional yang dibutuhkan.   |
| Pasca-kondisi | Transaksi tersimpan tepat satu kali pada penyimpanan pusat dan status sinkronisasi diperbarui. |

**Alur utama**

1. Koneksi internet terputus.
2. Sistem menampilkan status offline.
3. Kasir membuat transaksi.
4. Sistem menyimpan transaksi pada perangkat dan menandainya belum tersinkron.
5. Koneksi kembali tersedia.
6. Sistem mengirim transaksi ke penyimpanan pusat.
7. Sistem menandai transaksi tersinkron setelah menerima konfirmasi.

**Alur pengecualian**

- **E1.** Pengiriman terputus: sistem mengulang pengiriman dengan identitas transaksi yang sama.
- **E2.** Dua perangkat menghasilkan stok negatif setelah sinkronisasi: sistem mempertahankan transaksi dan menandai stok untuk ditinjau.
- **E3.** Perangkat belum menyelesaikan sinkronisasi: status tertunda tetap ditampilkan.

---

## 4. Spesifikasi Kebutuhan Non-Fungsional

Kebutuhan non-fungsional menjelaskan kualitas layanan sistem. Target yang belum ditentukan secara eksplisit oleh pemilik diberi label _usulan_ dan perlu divalidasi sebelum pembangunan.

### 4.1 Kinerja dan Latensi

| ID                | Pernyataan Kebutuhan                                                                                                                                          | Prioritas |
| ----------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-PERF-01` | Sistem **SEBAIKNYA** menampilkan hasil pencarian produk dalam waktu maksimal 2 detik pada kondisi online normal (usulan).                                     | Sebaiknya |
| `REQ-NFR-PERF-02` | Sistem **SEBAIKNYA** menyelesaikan penyimpanan transaksi online dalam waktu maksimal 3 detik setelah konfirmasi (usulan).                                     | Sebaiknya |
| `REQ-NFR-PERF-03` | Sistem **SEBAIKNYA** menampilkan dashboard ringkasan untuk rentang harian dalam waktu maksimal 5 detik pada volume data operasional yang disepakati (usulan). | Sebaiknya |
| `REQ-NFR-PERF-04` | Pembuatan laporan PDF **SEBAIKNYA** selesai dalam waktu maksimal 15 detik untuk rentang satu bulan (usulan).                                                  | Sebaiknya |

### 4.2 Konsistensi dan Integritas Data

| ID               | Pernyataan Kebutuhan                                                                                                                                 | Prioritas |
| ---------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-CON-01` | Sistem **HARUS** mengikat setiap transaksi, stok, pembayaran, piutang, dan catatan kas ke satu unit usaha yang sama.                                 | Wajib     |
| `REQ-NFR-CON-02` | Penyimpanan transaksi dan pengurangan stok **HARUS** dilakukan secara konsisten sehingga transaksi tidak tersimpan tanpa perubahan stok yang sesuai. | Wajib     |
| `REQ-NFR-CON-03` | Pembayaran bon **HARUS** mengurangi piutang dan menambah kas pada unit usaha asal tanpa menambah total penjualan.                                    | Wajib     |
| `REQ-NFR-CON-04` | Transfer internal **HARUS** mengurangi saldo unit asal dan menambah saldo unit tujuan dengan jumlah yang sama.                                       | Wajib     |
| `REQ-NFR-CON-05` | Perubahan harga produk **HARUS** tidak mengubah harga yang telah tersimpan pada transaksi terdahulu.                                                 | Wajib     |
| `REQ-NFR-CON-06` | Perhitungan keuntungan **HARUS** menggunakan harga modal batch persediaan yang dikeluarkan, bukan harga modal terbaru secara membabi buta.           | Wajib     |

### 4.3 Durabilitas, Cadangan, dan Keandalan

| ID               | Pernyataan Kebutuhan                                                                                                                                                              | Prioritas |
| ---------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-REL-01` | Data transaksi yang telah dikonfirmasi **HARUS** tetap tersimpan meskipun aplikasi ditutup atau perangkat dimulai ulang.                                                          | Wajib     |
| `REQ-NFR-REL-02` | Sistem **HARUS** membuat cadangan otomatis untuk data produk, transaksi, piutang, persediaan, kas, dan log audit ke lokasi terpisah dari penyimpanan utama.                       | Wajib     |
| `REQ-NFR-REL-03` | Interval pencadangan dan lama retensi cadangan **HARUS** ditetapkan sebelum peluncuran; usulan awal pencadangan harian dan retensi 7 hari (usulan; menunggu persetujuan Pemilik). | Wajib     |
| `REQ-NFR-REL-04` | Sistem **HARUS** menyediakan prosedur pemulihan data dari cadangan dan prosedur tersebut **HARUS** diuji sebelum peluncuran.                                                      | Wajib     |
| `REQ-NFR-REL-05` | Sistem **HARUS** tetap dapat menyimpan transaksi secara lokal ketika koneksi internet terputus.                                                                                   | Wajib     |
| `REQ-NFR-REL-06` | Jika penyimpanan transaksi gagal, sistem **TIDAK BOLEH** menampilkan status transaksi berhasil.                                                                                   | Wajib     |
| `REQ-NFR-REL-07` | Sistem **SEBAIKNYA** memberi peringatan kepada Pemilik apabila pencadangan otomatis gagal (usulan).                                                                               | Sebaiknya |

### 4.4 Keamanan

| ID               | Pernyataan Kebutuhan                                                                                                          | Prioritas |
| ---------------- | ----------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-SEC-01` | Sistem **HARUS** menyimpan PIN/kredensial dalam bentuk hash yang aman dan **TIDAK BOLEH** menyimpannya sebagai teks biasa.    | Wajib     |
| `REQ-NFR-SEC-02` | Sistem **HARUS** menerapkan pemeriksaan hak akses pada setiap fungsi penting, bukan hanya menyembunyikan menu pada antarmuka. | Wajib     |
| `REQ-NFR-SEC-03` | Sistem **HARUS** mengunci sesi setelah 5 menit tidak aktif dan meminta pengguna melakukan autentikasi ulang.                  | Wajib     |
| `REQ-NFR-SEC-04` | Sistem **HARUS** membatasi pengaturan ulang PIN kepada Pemilik.                                                               | Wajib     |
| `REQ-NFR-SEC-05` | Komunikasi antara perangkat dan server **HARUS** dienkripsi menggunakan HTTPS/TLS.                                            | Wajib     |
| `REQ-NFR-SEC-06` | Data transaksi offline **HARUS** disimpan pada penyimpanan lokal yang tidak dapat diakses oleh situs lain melalui browser.    | Wajib     |
| `REQ-NFR-SEC-07` | Log audit **HARUS** dilindungi dari perubahan atau penghapusan oleh pengguna biasa.                                           | Wajib     |

### 4.5 Kapasitas dan Skalabilitas

| ID                 | Pernyataan Kebutuhan                                                                                                            | Prioritas |
| ------------------ | ------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-SCALE-01` | Sistem **HARUS** mendukung penggunaan dari beberapa perangkat yang mengakses data usaha yang sama.                              | Wajib     |
| `REQ-NFR-SCALE-02` | Sistem **SEBAIKNYA** diuji dengan jumlah pengguna dan volume transaksi awal yang ditetapkan bersama Pemilik sebelum peluncuran. | Sebaiknya |
| `REQ-NFR-SCALE-03` | Kapasitas penyimpanan **HARUS** dapat ditingkatkan apabila volume transaksi, produk, dan riwayat persediaan bertambah.          | Wajib     |

### 4.6 Kegunaan dan Aksesibilitas

| ID               | Pernyataan Kebutuhan                                                                                                                      | Prioritas |
| ---------------- | ----------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-USA-01` | Antarmuka **HARUS** menggunakan Bahasa Indonesia.                                                                                         | Wajib     |
| `REQ-NFR-USA-02` | Antarmuka kasir **HARUS** menggunakan tombol besar, label yang jelas, dan langkah sesedikit mungkin untuk menyelesaikan transaksi.        | Wajib     |
| `REQ-NFR-USA-03` | Sistem **HARUS** menampilkan harga produk dengan jelas agar kasir dapat melayani pelanggan tanpa meminta konfirmasi harga kepada Pemilik. | Wajib     |
| `REQ-NFR-USA-04` | Sistem **HARUS** dapat digunakan pada layar ponsel Android dan komputer/laptop melalui browser modern.                                    | Wajib     |
| `REQ-NFR-USA-05` | Pesan kesalahan **HARUS** menjelaskan penyebab masalah dan tindakan yang dapat dilakukan pengguna.                                        | Wajib     |
| `REQ-NFR-USA-06` | Sistem **SEBAIKNYA** dapat dipelajari oleh kasir Rumahan melalui pelatihan singkat dan panduan penggunaan sederhana (usulan).             | Sebaiknya |

### 4.7 Kompatibilitas

| ID                | Pernyataan Kebutuhan                                                                                                        | Prioritas |
| ----------------- | --------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-COMP-01` | Sistem **HARUS** mendukung tampilan responsif pada ukuran layar ponsel, tablet, dan komputer.                               | Wajib     |
| `REQ-NFR-COMP-02` | Fitur offline **HARUS** menggunakan kemampuan penyimpanan lokal browser/perangkat yang tersedia pada browser yang didukung. | Wajib     |
| `REQ-NFR-COMP-03` | Sistem **SEBAIKNYA** diuji pada versi Android dan browser yang benar-benar digunakan Rumahan sebelum peluncuran.            | Sebaiknya |

### 4.8 Pemeliharaan

| ID               | Pernyataan Kebutuhan                                                                                                                         | Prioritas |
| ---------------- | -------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-NFR-MNT-01` | Perubahan data penting dan struktur penyimpanan **HARUS** dilakukan dengan mekanisme yang dapat ditelusuri dan diuji.                        | Wajib     |
| `REQ-NFR-MNT-02` | Sistem **HARUS** menyediakan mekanisme ekspor cadangan dan pemulihan yang terdokumentasi.                                                    | Wajib     |
| `REQ-NFR-MNT-03` | Perubahan aplikasi **HARUS** diuji terhadap alur penjualan, bon, persediaan, kas, dan sinkronisasi sebelum diterapkan pada penggunaan aktif. | Wajib     |

---

## 5. Antarmuka Eksternal

| Antarmuka          | Persyaratan                                                                                                                                                                 |
| ------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Antarmuka pengguna | Aplikasi web responsif berbahasa Indonesia. Kasir menggunakan tampilan ponsel dengan tombol besar dan langkah minimal; Pemilik dapat menggunakan ponsel atau komputer.      |
| Perangkat          | Ponsel Android dan komputer/laptop dengan browser modern. Pengguna dapat bergantian menggunakan perangkat, tetapi harus masuk dengan akun/PIN masing-masing.                |
| Pencarian produk   | Pencarian berdasarkan nama dan kategori **HARUS** tersedia. Pemindaian barcode menggunakan kamera merupakan fitur yang diharapkan dan diprioritaskan sebagai **Sebaiknya**. |
| Koneksi            | Sistem menggunakan koneksi internet untuk sinkronisasi pusat. Penjualan tetap dapat dicatat secara lokal saat offline.                                                      |
| Ekspor laporan     | Laporan dapat diunduh dalam format PDF. Format XLSX/CSV tidak termasuk kebutuhan yang disepakati.                                                                           |
| Notifikasi         | Notifikasi dalam aplikasi untuk stok habis dan pengeluaran yang baru dicatat. Daftar stok rendah tersedia pada halaman persediaan.                                          |
| Pencetakan         | Sistem tidak mensyaratkan printer struk atau perangkat cetak khusus.                                                                                                        |

---

## 6. Matriks Keterlacakan Kebutuhan (RTM)

Matriks berikut merupakan daftar kebutuhan utama yang akan ditautkan dengan desain dan kasus uji pada tahap perancangan serta pengujian. Kolom Desain/Kode merujuk ke bagian SDD v0.1; hasil verifikasi diisi pada tahap pengujian. Konvensi ID kasus uji: `TC-<KODE>-<nomor>` dengan kode dan nomor yang sama dengan ID kebutuhan, tanpa `F` atau `NFR` dan dengan jumlah digit yang sama (contoh: `REQ-F-SAL-001` → `TC-SAL-001`; `REQ-NFR-SEC-01` → `TC-SEC-01`).

| ID Kebutuhan     | Deskripsi                                   | Desain / Kode                | Kasus Uji  | Status      |
| ---------------- | ------------------------------------------- | ---------------------------- | ---------- | ----------- |
| `REQ-F-SAL-001`  | Pemilihan unit usaha pada transaksi         | SDD 4.2.5 (langkah 1)        | TC-SAL-001 | Belum diuji |
| `REQ-F-SAL-009`  | Pembayaran tunai dan bon sebagian           | SDD 4.2.5 (langkah 5), 4.2.8 | TC-SAL-009 | Belum diuji |
| `REQ-F-SAL-013`  | Stok berkurang saat penjualan bon           | SDD 4.2.5, 4.2.7             | TC-SAL-013 | Belum diuji |
| `REQ-F-CRD-006`  | Perhitungan sisa piutang                    | SDD 4.2.8                    | TC-CRD-006 | Belum diuji |
| `REQ-F-CRD-008`  | Pembayaran bon bukan penjualan baru         | SDD 4.2.8, 1.4 (DA-08)       | TC-CRD-008 | Belum diuji |
| `REQ-F-PRD-005`  | Konversi satuan pembelian dan penjualan     | SDD 4.2.4, 4.2.6             | TC-PRD-005 | Belum diuji |
| `REQ-F-INV-004`  | Pencatatan batch harga modal                | SDD 4.2.6, 4.2.7, 5.5        | TC-INV-004 | Belum diuji |
| `REQ-F-INV-005`  | Pengeluaran stok batch lama terlebih dahulu | SDD 4.2.7, 5.5               | TC-INV-005 | Belum diuji |
| `REQ-F-FIN-009`  | Transfer kas antarunit usaha                | SDD 4.2.9                    | TC-FIN-009 | Belum diuji |
| `REQ-F-OPS-006`  | Perhitungan selisih kas harian              | SDD 4.2.10                   | TC-OPS-006 | Belum diuji |
| `REQ-F-USR-006`  | Penguncian sesi setelah 5 menit             | SDD 4.2.1, 7.1               | TC-USR-006 | Belum diuji |
| `REQ-F-RPT-005`  | Laporan keuntungan per unit usaha           | SDD 4.2.11                   | TC-RPT-005 | Belum diuji |
| `REQ-F-RPT-014`  | Ekspor laporan PDF                          | SDD 4.2.11                   | TC-RPT-014 | Belum diuji |
| `REQ-F-OFF-004`  | Sinkronisasi transaksi offline              | SDD 4.2.12, 9.2              | TC-OFF-004 | Belum diuji |
| `REQ-F-AUD-002`  | Log audit perubahan data                    | SDD 4.2.13, 7.3              | TC-AUD-002 | Belum diuji |
| `REQ-NFR-SEC-01` | Penyimpanan PIN dalam bentuk hash           | SDD 4.2.1, 7.1, 1.4 (DA-10)  | TC-SEC-01  | Belum diuji |
| `REQ-NFR-REL-02` | Cadangan otomatis data penting              | SDD 3.1, 8.1, 11.1           | TC-REL-02  | Belum diuji |
| `REQ-NFR-USA-02` | Antarmuka sederhana dan tombol besar        | SDD 2.2 (Kegunaan)           | TC-USA-02  | Belum diuji |

---

## 7. Kriteria Penerimaan

Sistem dinyatakan siap digunakan setelah kriteria berikut dipenuhi dan hasilnya disetujui oleh Pemilik:

- [ ] Seluruh kebutuhan berprioritas Wajib telah memiliki kasus uji dan dinyatakan lulus.
- [ ] Penjualan tunai, bon, dan kombinasi tunai-bon dapat diselesaikan dengan perhitungan yang benar.
- [ ] Penjualan bon mengurangi stok, menambah piutang, dan tidak menambah penerimaan kas sebelum pembayaran diterima.
- [ ] Pembayaran bon mengurangi piutang dan menambah kas tanpa tercatat sebagai penjualan baru.
- [ ] Persediaan tiga unit usaha terpisah dan transaksi pada satu unit tidak mengubah stok unit lain.
- [ ] Pembelian barang menyimpan batch harga modal; pengeluaran stok mengikuti urutan batch lama terlebih dahulu.
- [ ] Penyesuaian stok dan barang rusak tercatat dengan alasan serta identitas pengguna.
- [ ] Saldo kas, pengeluaran, penarikan rumah tangga, dan transfer internal dapat direkonsiliasi per unit usaha.
- [ ] Penutupan harian meminta kas fisik, menghitung selisih, dan menyimpan alasan selisih.
- [ ] Kasir tidak dapat mengubah harga, mengelola stok, atau melihat laporan keuntungan.
- [ ] Setiap aktivitas penting dapat ditelusuri ke pengguna yang melakukannya.
- [ ] Uji offline menunjukkan transaksi tersimpan lokal dan tersinkron tanpa duplikasi setelah koneksi pulih.
- [ ] Laporan dapat difilter berdasarkan rentang tanggal dan diunduh sebagai PDF.
- [ ] Pemilik menyetujui hasil User Acceptance Testing (UAT).

---

## 8. Daftar Periksa Validasi SRS

| Pemeriksaan                                                                       | Status               |
| --------------------------------------------------------------------------------- | -------------------- |
| Setiap kebutuhan fungsional memiliki ID unik dan prioritas                        | Terpenuhi            |
| Kebutuhan fungsional diturunkan dari hasil wawancara                              | Terpenuhi            |
| Hak akses Pemilik dan Kasir telah dirumuskan                                      | Terpenuhi            |
| Pemisahan tiga unit usaha telah dirumuskan                                        | Terpenuhi            |
| Perlakuan penjualan bon dan pembayaran piutang telah dibedakan                    | Terpenuhi            |
| Perhitungan harga pokok berdasarkan batch persediaan telah dirumuskan             | Terpenuhi            |
| Target teknis non-fungsional yang belum diputuskan diberi label usulan            | Terpenuhi            |
| Frekuensi pencadangan dan retensi cadangan telah disetujui Pemilik                | Belum                |
| Kewenangan Kasir untuk koreksi transaksi dan pengeluaran telah dikonfirmasi       | Disepakati 10 Desember 2026 |
| Kebijakan detail pembagian pembayaran bon ke transaksi piutang telah dikonfirmasi | Belum                |
| RTM terisi lengkap dengan desain, kode, dan hasil uji                             | Belum                |
| Seluruh kebutuhan berstatus Wajib telah diuji                                     | Belum                |

---

## 9. Keputusan yang Masih Memerlukan Konfirmasi

Bagian ini mencatat keputusan yang masih menunggu kesepakatan Pemilik. Keputusan mengenai hak Kasir untuk mencatat pengeluaran operasional dan mengoreksi transaksi sudah ditetapkan untuk rancangan v0.1 dan dicantumkan di matriks hak akses. Daftar ini identik dengan SDD bagian 13.1.

| #   | Topik                      | Keputusan yang perlu disepakati                                                                                                                                                                                                                                             | Disepakati |
| --- | -------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :--------: |
| 1   | Pembayaran bon             | Apakah pembayaran sebagian harus dialokasikan ke bon tertentu yang dipilih, atau boleh mengurangi total piutang pelanggan secara berurutan?                                                                                                                                 |     ☐      |
| 2   | Pencadangan                | Berapa kali pencadangan dilakukan, berapa lama data cadangan disimpan, dan siapa yang menerima peringatan jika gagal? Usulan v0.1: harian, retensi 7 hari, peringatan ke Pemilik. Penyedia penyimpanan cadangan dan target RPO/RTO juga dibahas pada butir ini.              |     ☐      |
| 3   | Batas penggunaan offline   | Berapa lama sistem diharapkan tetap beroperasi offline dan berapa banyak transaksi yang harus dapat ditampung pada perangkat?                                                                                                                                               |     ☐      |
| 4   | Satuan dan konversi        | Daftar produk mana saja yang memerlukan konversi satuan selain beras 50 kg ke kilogram?                                                                                                                                                                                     |     ☐      |
| 5   | Penentuan batch harga jual | Apakah harga jual baru selalu diterapkan hanya pada stok batch baru ketika harga modal berubah, untuk seluruh jenis produk?                                                                                                                                                 |     ☐      |
| 6   | Penutupan harian           | Apakah penutupan dilakukan pada jam tertentu atau kapan saja setelah Pemilik selesai merekap operasional?                                                                                                                                                                   |     ☐      |
| 7   | Notifikasi                 | Apakah notifikasi stok habis dan pengeluaran cukup tampil di aplikasi, atau juga perlu pemberitahuan di luar aplikasi?                                                                                                                                                      |     ☐      |
| 8   | Target kinerja             | Target waktu respons dan kapasitas transaksi final perlu disesuaikan dengan perangkat dan biaya implementasi.                                                                                                                                                               |     ☐      |
| 9   | Pembayaran kulakan         | Apakah pembayaran kulakan selalu langsung mengurangi kas unit usaha, atau dapat dicatat belum dibayar?                                                                                                                                                                      |     ☐      |
| 10  | Hosting dan anggaran       | Ketentuan layanan hosting dan penyimpanan (batas paket, penggunaan komersial) serta anggaran bulanan infrastruktur perlu disetujui sebelum produksi.                                                                                                                        |     ☐      |
| 11  | Unlock offline             | Sesi terkunci dibuka saat offline dengan verifier PIN lokal di perangkat (keputusan sementara pengembang). Berapa kali salah PIN diizinkan dan berapa lama verifier berlaku sejak login online terakhir? Usulan: 5 kali dan 7 hari.                                         |     ☐      |
