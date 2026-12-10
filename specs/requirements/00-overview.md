# Requirements & Design Overview

## Tujuan dan cakupan

Direktori ini memuat kebutuhan dan desain sistem yang diorganisasi per modul. Untuk modul yang sudah tersedia, file `requirements.md` menjadi acuan kebutuhan dan acceptance criteria, sedangkan `design.md` menjadi acuan rancangan teknis modul. `INDEX.md` memetakan seluruh dokumen.

Keputusan lintas modul dicatat di [Decision Log](decision-log.md). Aturan wajib proyek berada di [Constitution](../00-constitution.md).

## Konteks sistem

Sistem mengelola penjualan, persediaan, piutang, kas, dan laporan untuk unit usaha sembako, air galon, dan LPG. Aplikasi berupa PWA berbahasa Indonesia; backend Java/Spring menjadi sumber kebenaran setelah transaksi diterima. Frontend dapat menyimpan transaksi yang didukung secara lokal ketika offline dan mengirimkannya saat koneksi pulih.

Arsitektur backend adalah modular monolith. Batas modul, teknologi, dan prinsip akses data mengikuti [ARCHITECTURE.md](../../ARCHITECTURE.md). Semua otorisasi ditegakkan backend.

## Aturan desain lintas modul

- Uang disimpan dalam Rupiah utuh dan ditampilkan dalam Rupiah; waktu disimpan dalam UTC dan ditampilkan sebagai WIB.
- Transaksi mengikat data operasional ke unit usaha yang benar.
- Perubahan historis dilakukan melalui koreksi/pembatalan yang dapat ditelusuri, bukan penghapusan permanen.
- Operasi yang terkait harus atomik dan pengiriman ulang aman dari duplikasi.
- Data sensitif dan akses peran mengikuti Constitution dan kontrak OpenAPI.
- Perubahan kebutuhan dan desain dicatat langsung pada dokumen modul terdampak serta diperbarui pada RTM.

## Glosarium ringkas

| Istilah       | Arti                                                                                           |
| ------------- | ---------------------------------------------------------------------------------------------- |
| Unit usaha    | Sembako, air galon, atau LPG dengan pencatatan operasional masing-masing.                      |
| Bon           | Bagian nilai penjualan yang belum dibayar dan menjadi piutang pelanggan.                       |
| Batch         | Kelompok stok yang diterima dengan harga modal dan harga jual tersimpan.                       |
| HPP           | Harga pokok barang yang benar-benar terjual.                                                   |
| `client_uuid` | Identitas transaksi yang dibuat klien dan dipakai kembali pada retry untuk mencegah duplikasi. |
| RTM           | Matriks keterlacakan dari kebutuhan ke desain dan kriteria uji.                                |

## Status pemecahan

Sales, Inventory, Sync, Audit, Finance, Operations, Identity, Reporting, Notifications, Settings, Master, Product, dan Credit telah dipecah. Inventory mencakup pembelian/kulakan dan stok dengan batas teknis `PUR` dan `INV`; Sync mengelola outbox offline, retry, status, dan konflik; Audit mengelola jejak aktivitas penting dan akses baca Pemilik; Finance mengelola ledger kas dan dampak keuangan per unit; Operations mengelola pembukaan, penutupan, dan rekonsiliasi harian; Identity mengelola akun, peran, PIN, dan sesi melalui batas AUTH/USR; Reporting mengagregasi data baca lintas domain dengan akses berdasarkan peran; Notifications menyajikan notifikasi stok habis dan pengeluaran baru di dalam aplikasi kepada Pemilik; Settings mengelola identitas usaha dan proses backup/pemulihan; Master menyediakan unit usaha dan kategori produk per unit; Product mengelola produk, satuan, harga, dan riwayat harga tanpa mengambil alih batch INV; Credit mengelola direktori pelanggan global, piutang per transaksi bon, pembayaran, dan alokasi tanpa mencampur unit usaha asal. Modul lain akan ditambahkan ke index dan RTM saat dokumennya tersedia. Baris yang belum memiliki pemetaan implementasi atau hasil uji tetap ditandai belum diverifikasi.
