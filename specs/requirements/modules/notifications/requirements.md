# Notifications (NTF) — Requirements

> Kebutuhan notifikasi dalam aplikasi untuk stok habis dan pengeluaran baru, termasuk status baca per pengguna.

## Cakupan dan penerima

NTF menyimpan dan menyajikan notifikasi yang diterbitkan oleh modul pemilik peristiwa. Kanal yang didukung hanya notifikasi dalam aplikasi. Penerima notifikasi stok habis dan pengeluaran baru adalah Pemilik; Kasir tidak menerima kedua jenis notifikasi tersebut. Penerima ini mengikuti keputusan kanal #7 dan konfirmasi Pemilik.

NTF tidak menggantikan tampilan stok rendah di Inventory, validasi transaksi, atau catatan transaksi di FIN/INV.

## Kebutuhan fungsional terkait

| ID              | Pernyataan kebutuhan                                                                                           | Prioritas |
| --------------- | -------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-INV-016` | Sistem **HARUS** menampilkan notifikasi stok habis; daftar stok rendah tetap tersedia pada halaman persediaan. | Wajib     |
| `REQ-F-FIN-014` | Sistem **HARUS** memberikan notifikasi ketika pengeluaran baru dicatat.                                        | Wajib     |

Kebutuhan tersebut dimiliki domain Inventory dan Finance; NTF bertanggung jawab atas pembuatan dan penyajian notifikasinya.

| ID               | Kebutuhan lintas modul                                                                                                                                                                                                                                                             |
| ---------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `REQ-NFR-REL-07` | Sistem **SEBAIKNYA** memberi notifikasi dalam aplikasi kepada Pemilik setiap kali proses backup otomatis tercatat gagal. Perilaku notifikasi diatur oleh [Decision Log #14](../../decision-log.md), sedangkan kebijakan backup mengikuti [Decision Log #2](../../decision-log.md). |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                               |
| ------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-NTF-001` | **Given** stok suatu produk mencapai nol setelah perubahan stok berhasil dicatat, **when** Inventory menerbitkan peristiwa stok habis, **then** NTF membuat notifikasi dalam aplikasi untuk Pemilik yang mencantumkan produk dan unit terkait; stok rendah saja tidak membuat notifikasi dan tetap ditampilkan pada Inventory. (`REQ-F-INV-016`, Decision Log #7) |
| `AC-NTF-002` | **Given** pengeluaran operasional berhasil dicatat, **when** Finance menerbitkan peristiwa pengeluaran baru, **then** NTF membuat notifikasi dalam aplikasi untuk Pemilik yang merujuk pengeluaran terkait. (`REQ-F-FIN-014`, Decision Log #7)                                                                                                                    |
| `AC-NTF-003` | **Given** Pemilik menerima notifikasi, **when** ia membuka daftar notifikasi atau menandai salah satu telah dibaca, **then** daftar dan status baca pengguna tersebut diperbarui; status baca tidak mengubah status notifikasi untuk pengguna lain.                                                                                                               |
| `AC-NTF-004` | **Given** Kasir meminta daftar atau mencoba menandai notifikasi jenis stok habis/pengeluaran sebagai dibaca, **when** permintaan mencapai backend, **then** backend tidak memberikan notifikasi yang ditujukan kepada Pemilik. (`REQ-F-USR-005`, `CON-10`)                                                                                                        |
| `AC-NTF-005` | **Given** peristiwa sumber gagal disimpan sebagai transaksi bisnis, **when** NTF menerima atau memproses pesan, **then** notifikasi sukses tidak dibuat untuk transaksi yang tidak berhasil. NTF tidak boleh menjadi pengganti status transaksi sumber. (`CON-03`, `CON-09`)                                                                                      |
| `AC-NTF-006` | **Given** proses backup otomatis berakhir dengan status gagal yang tercatat, **when** SET/INFRA menerbitkan peristiwa kegagalan, **then** NTF membuat notifikasi dalam aplikasi untuk Pemilik pada setiap proses gagal; kanal eksternal tidak digunakan. (`REQ-NFR-REL-07`, Decision Log #14)                                                                     |

## Batas modul

- Notifikasi stok habis dan pengeluaran baru hanya dikirim di dalam aplikasi kepada Pemilik; kanal luar aplikasi tidak digunakan ([Decision Log #7](../../decision-log.md)).
- Daftar produk stok rendah tetap berada di halaman Inventory dan bukan notifikasi.
- Kegagalan backup yang tercatat mengirim notifikasi in-app kepada Pemilik sesuai [Decision Log #14](../../decision-log.md); jadwal, retensi, lokasi terpisah, RPO, dan RTO ditetapkan di [Decision Log #2](../../decision-log.md). Penyedia object storage dipilih saat implementasi dengan paket gratis/masa uji coba; upgrade berbayar memerlukan persetujuan Pemilik ([Decision Log #10](../../decision-log.md)).
- Retensi, pengarsipan, dan penghapusan notifikasi belum ditetapkan.
