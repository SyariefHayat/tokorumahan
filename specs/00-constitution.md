# Constitution — Sistem Manajemen Toko Rumahan

## 1. Prinsip Data dan Keuangan

### CON-01 — Representasi Uang

- Semua nilai uang disimpan sebagai `BIGINT` dalam satuan rupiah penuh.
- Dilarang menggunakan `FLOAT` atau `DOUBLE` untuk menyimpan dan menghitung uang.
- Format mata uang hanya dilakukan pada lapisan presentasi.

### CON-02 — Pemisahan Unit Usaha

- Data transaksi, persediaan/pergerakan stok, piutang/pembayaran, kas, dan data master yang khusus untuk satu unit usaha wajib memiliki `business_unit_id` yang valid.
- Data tersebut tidak boleh tercampur antarunit usaha tanpa proses transfer yang tercatat dan sah.
- Data bersama yang tidak dimiliki satu unit—seperti akun `users`, direktori `customers`, dan `app_settings`—boleh tidak memiliki `business_unit_id` jika cakupan globalnya dinyatakan pada desain skema. Relasi operasionalnya, seperti piutang dan pembayaran, tetap wajib terikat ke unit usaha asal.
- Server wajib memvalidasi akses pengguna terhadap unit usaha terkait.

### CON-03 — Integritas Transaksi

- Operasi bisnis yang saling bergantung wajib dijalankan secara atomik dalam satu transaksi database.
- Penjualan, pengurangan stok, pencatatan kelompok stok yang diambil, pembayaran, dan pembentukan piutang yang terkait harus berhasil seluruhnya atau dibatalkan seluruhnya.
- Kegagalan tidak boleh meninggalkan data parsial.
- Integritas penting harus ditegakkan melalui constraint database, bukan hanya validasi aplikasi.

### CON-04 — Riwayat Tidak Boleh Dihilangkan

- Ledger, `cash_transactions`, `stock_movements`, dan `audit_logs` bersifat append-only.
- Record historis tidak boleh diubah atau dihapus untuk menyamarkan keadaan sebelumnya.
- Koreksi dilakukan dengan membuat record koreksi, pembatalan, atau penyesuaian baru yang merujuk record asal.
- Setiap koreksi wajib menyimpan alasan dan pelakunya.

## 2. Prinsip Persediaan dan Transaksi Bisnis

### CON-05 — Persediaan Berbasis Kelompok Stok (Kulakan)

- Setiap kegiatan kulakan dicatat sebagai kelompok stok (batch) yang menyimpan identitas kelompok, jumlah awal, kuantitas tersisa, harga modal (biaya perolehan), harga jual, dan waktu penerimaan.
- Harga jual ditetapkan secara manual oleh Pemilik dan tidak dihitung otomatis berdasarkan persentase keuntungan atau rumus tertentu.
- Kulakan baru dengan harga modal berbeda dapat memiliki harga jual berbeda tanpa mengubah harga jual kelompok stok lama.
- Pengambilan barang mengikuti kondisi fisik dan keputusan operasional toko; sistem tidak mewajibkan FIFO.
- Setiap penjualan wajib mencatat kelompok stok yang benar-benar diambil beserta kuantitasnya, agar pengurangan persediaan dan dasar perhitungan keuntungan dapat ditelusuri.
- Stok tidak boleh berubah hanya dengan mengubah saldo; setiap perubahan harus memiliki catatan pergerakan stok.
- Kuantitas tersisa suatu kelompok stok tidak boleh bernilai negatif.

### CON-06 — Pemisahan Penjualan, Bon, Kas, dan Laba

- Pembayaran bon/piutang merupakan pelunasan kewajiban pelanggan, bukan transaksi penjualan baru.
- Jika pelanggan membayar bon sekaligus membeli barang, keduanya dicatat sebagai aktivitas terpisah.
- Arus kas, penerimaan kas, pendapatan penjualan, piutang, persediaan, pembelian persediaan, pengeluaran, dan laba merupakan konsep berbeda dan tidak boleh dicampur dalam laporan.
- Pembelian persediaan tidak langsung dianggap sebagai beban harga pokok penjualan.
- Harga modal kelompok stok yang benar-benar terjual menjadi dasar perhitungan biaya barang terjual.
- Keuntungan kotor per unit adalah selisih harga jual dan harga modal kelompok stok yang benar-benar terjual.
- Keuntungan kotor tidak sama dengan laba bersih karena belum memperhitungkan biaya operasional dan pengeluaran lainnya.
- Transfer kas antarunit tidak boleh dihitung sebagai pendapatan atau beban usaha.

## 3. Prinsip API dan Sinkronisasi Offline

### CON-07 — Kontrak API sebagai Acuan

- `contracts/openapi.yaml` adalah sumber kebenaran (single source of truth) kontrak API.
- Perubahan endpoint, parameter, request, response, dan skema wajib diperbarui pada kontrak terlebih dahulu.
- Frontend dan backend harus mengikuti kontrak yang telah disepakati.
- Perubahan yang memutus kompatibilitas harus dikelola secara eksplisit.

### CON-08 — Idempotensi Perintah Klien

- Setiap perintah/transaksi dari perangkat klien wajib membawa ID unik yang dibuat oleh klien.
- Server wajib menerapkan idempotensi agar pengiriman ulang perintah yang sama tidak membuat transaksi ganda.
- Penggunaan ID yang sama dengan isi perintah berbeda harus ditolak atau ditangani sebagai konflik.
- Hasil pemrosesan ID yang telah diterima harus dapat dikenali saat klien melakukan retry.

### CON-09 — Konsistensi Sinkronisasi

- Transaksi yang belum berhasil disinkronkan harus tetap tersimpan secara lokal (IndexedDB) sampai berhasil disinkronkan.
- Klien harus dapat membedakan status transaksi: tertunda, sedang dikirim, berhasil, atau gagal.
- Server menjadi sumber kebenaran data bersama setelah sinkronisasi berhasil.
- Konflik data tidak boleh diselesaikan dengan menimpa data otomatis tanpa aturan yang terdokumentasi.
- Sinkronisasi harus aman terhadap retry, koneksi terputus, dan pengiriman ulang kumpulan transaksi sinkronisasi.

## 4. Prinsip Keamanan dan Akses

### CON-10 — Otorisasi Wajib di Server

- Semua endpoint wajib memeriksa autentikasi dan otorisasi di sisi server.
- Menyembunyikan menu atau tombol pada frontend bukan mekanisme otorisasi.
- Hak akses Pemilik dan Kasir harus diterapkan pada setiap operasi dan data.
- Kasir tidak boleh memperoleh laporan keuangan, harga modal, atau keuntungan milik Pemilik, termasuk melalui pemanggilan API langsung.

### CON-11 — Perlindungan Kredensial dan Sesi

- PIN tidak boleh disimpan dalam bentuk teks biasa.
- PIN harus disimpan menggunakan algoritma hashing yang sesuai untuk kredensial.
- Percobaan login/verifikasi PIN harus dibatasi.
- Sesi pengguna harus terkunci otomatis setelah lima menit tidak aktif.
- PIN dan token autentikasi tidak boleh ditulis ke log.

### CON-12 — Audit Tindakan Penting

- Perubahan harga (harga modal dan harga jual kelompok stok), penyesuaian stok, koreksi transaksi, pengeluaran, penarikan pemilik, transfer kas, perubahan pengguna, dan penutupan harian harus dapat ditelusuri.
- Audit log sekurang-kurangnya menyimpan pelaku, waktu, jenis tindakan, objek terdampak, dan informasi perubahan yang relevan.
- Audit log tidak boleh diubah atau dihapus melalui alur aplikasi normal.

## 5. Prinsip Waktu dan Database

### CON-13 — Standar Waktu

- Timestamp disimpan menggunakan `TIMESTAMPTZ` dalam UTC.
- Waktu ditampilkan kepada pengguna dalam zona waktu `Asia/Jakarta` (WIB).
- Tanggal operasional toko ditentukan berdasarkan zona waktu bisnis, bukan zona waktu perangkat pengguna.
- Waktu dari perangkat klien tidak boleh menjadi satu-satunya sumber waktu yang dipercaya untuk pencatatan penting.

### CON-14 — Migrasi Skema Database

- Perubahan skema database wajib dikelola melalui migration yang tersimpan di version control.
- Flyway digunakan sebagai alat migrasi skema.
- Migration yang sudah diterapkan pada lingkungan bersama/produksi tidak boleh diedit atau ditulis ulang.
- Perubahan terhadap migration yang sudah diterapkan harus dibuat sebagai migration baru.
- Hibernate/JPA tidak boleh mengubah skema otomatis di lingkungan produksi; gunakan validasi skema.

## 6. Prinsip Kualitas dan Pengujian

### CON-15 — Pengujian Terlacak ke Kebutuhan

- Setiap pengujian kebutuhan bisnis atau nonfungsional wajib mencantumkan satu atau lebih ID `REQ-ID` yang diuji.
- Pengujian tanpa keterkaitan kebutuhan harus memiliki alasan yang jelas.
- Perubahan kebutuhan, kontrak API, atau aturan bisnis harus diikuti peninjauan terhadap pengujian terkait.

### CON-16 — Pengujian Integritas dan Kegagalan

- Fitur transaksi wajib diuji pada kondisi berhasil, gagal, retry, dan kondisi batas.
- Pengujian harus mencakup transaksi ganda, sinkronisasi offline, konsistensi stok, pencatatan kelompok stok yang diambil, perhitungan keuntungan kotor per kelompok stok dengan harga modal berbeda, pembayaran bon, dan pembatasan akses.
- Pengujian transaksi atomik harus memastikan kegagalan tidak meninggalkan data parsial.
- Pengujian migration harus memastikan skema sesuai dengan model aplikasi dan constraint.

## 7. Tata Kelola Constitution

1. Aturan berlaku untuk seluruh anggota tim dan seluruh bagian sistem.
2. Penyimpangan dari aturan wajib dicatat sebagai Architecture Decision Record (ADR), disertai alasan dan dampaknya, serta ditinjau bersama tim.
3. Perubahan Constitution harus melalui review tim dan disimpan dalam version control.
4. Konflik antara dokumen desain, implementasi, dan Constitution harus diselesaikan secara eksplisit.
5. Dokumen desain dapat diperbarui apabila terdapat perubahan kebutuhan atau keputusan baru dari Pemilik usaha.
6. Rancangan dan artefak teknis wajib divalidasi oleh Pemilik usaha sebelum diterapkan secara operasional.
