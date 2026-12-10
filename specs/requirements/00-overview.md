# Requirements & Design Overview

## Tujuan dan sumber kebenaran

Dokumen modul di direktori ini adalah pecahan turunan untuk memudahkan implementasi dan peninjauan per kapabilitas. **SRS.md tetap sumber kebutuhan kanonis** dan **SDD.md tetap sumber desain sistem kanonis**. Perubahan kebutuhan dicatat pada SRS terlebih dahulu; perubahan desain sistem pada SDD; dokumen modul kemudian diselaraskan.

Dokumen sumber yang disetujui:

- [SRS v0.1](SRS.md) — kebutuhan fungsional, non-fungsional, hak akses, dan keputusan yang belum diputuskan.
- [SDD v0.1](SDD.md) — arsitektur, desain modul, data, API, keamanan, dan alur teknis.
- [Decision Log](decision-log.md) — status keputusan dan default sementara.
- [Constitution](../00-constitution.md) — prinsip wajib untuk implementasi.

## Konteks sistem

Sistem mengelola penjualan, persediaan, piutang, kas, dan laporan untuk unit usaha sembako, air galon, dan LPG. Aplikasi berupa PWA berbahasa Indonesia; backend Java/Spring menjadi sumber kebenaran setelah transaksi diterima. Frontend dapat menyimpan transaksi yang didukung secara lokal ketika offline dan mengirimkannya saat koneksi pulih.

Arsitektur backend adalah modular monolith. Batas modul, teknologi, dan prinsip akses data mengikuti [ARCHITECTURE.md](../../ARCHITECTURE.md) dan SDD. Semua otorisasi ditegakkan backend.

## Aturan desain lintas modul

- Uang disimpan dalam Rupiah utuh; waktu disimpan dalam UTC dan ditampilkan sebagai WIB.
- Transaksi mengikat data operasional ke unit usaha yang benar.
- Perubahan historis dilakukan melalui koreksi/pembatalan yang dapat ditelusuri, bukan penghapusan permanen.
- Operasi yang terkait harus atomik dan pengiriman ulang aman dari duplikasi.
- Data sensitif dan akses peran mengikuti Constitution, SRS, dan kontrak OpenAPI.
- Jika dokumen turunan berbeda dari SRS/SDD/Constitution, catat perbedaannya dan selaraskan; jangan diam-diam mengubah sumber kanonis.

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

Sales adalah modul pertama yang dipecah. RTM dan navigasi akan diperluas seiring modul lain diturunkan dari SRS dan SDD. Baris yang belum memiliki kode atau pengujian implementasi tetap ditandai belum tersedia.
