# Settings (SET) — Requirements

> Pengaturan identitas unit usaha dan pengelolaan proses backup serta pemulihan data.

## Cakupan dan aktor

SET mengelola nama unit usaha, alamat, nomor kontak, kebijakan backup, catatan proses backup, dan panduan pemulihan. Pemilik dapat mengubah identitas usaha. Proses backup dan pemulihan dijalankan oleh mekanisme operasional yang terotorisasi; pengguna tidak dapat melewati otorisasi backend.

## Kebutuhan

| ID               | Pernyataan kebutuhan                                                                                                                                                                                                             | Prioritas |
| ---------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-AUD-004`  | Sistem **HARUS** menyediakan pengaturan nama unit usaha dan identitas dasar usaha kepada Pemilik. Untuk cakupan SET, identitas dasar mencakup alamat dan nomor kontak.                                                           | Wajib     |
| `REQ-NFR-REL-02` | Sistem **HARUS** membuat cadangan otomatis data produk, transaksi, piutang, persediaan, kas, dan log audit ke lokasi terpisah dari penyimpanan utama.                                                                            | Wajib     |
| `REQ-NFR-REL-03` | Sistem **HARUS** menjalankan backup otomatis setiap hari pukul 02.00 WIB dan mempertahankan backup selama 7 hari. Kebijakan ini ditetapkan di [Decision Log #2](../../decision-log.md).                                          | Wajib     |
| `REQ-NFR-REL-04` | Sistem **HARUS** menyediakan prosedur pemulihan data dari backup dan prosedur tersebut **HARUS** diuji sebelum peluncuran; target RPO maksimal 24 jam dan RTO maksimal 8 jam mengikuti [Decision Log #2](../../decision-log.md). | Wajib     |
| `REQ-NFR-REL-07` | Jika proses backup otomatis tercatat gagal, sistem **SEBAIKNYA** memberi notifikasi dalam aplikasi kepada Pemilik sesuai [Decision Log #14](../../decision-log.md).                                                              | Sebaiknya |
| `REQ-NFR-MNT-02` | Sistem **HARUS** menyediakan mekanisme ekspor backup dan prosedur pemulihan yang terdokumentasi.                                                                                                                                 | Wajib     |

Aturan format waktu WIB dan Rupiah adalah ketentuan presentasi lintas sistem, bukan preferensi yang dapat diubah di SET. Perubahan identitas usaha tidak boleh mengubah atau menghapus riwayat transaksi.

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                  |
| ------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-SET-001` | **Given** Pemilik memilih unit usaha, **when** nama, alamat, atau nomor kontak yang valid disimpan, **then** nilai baru tersimpan untuk unit tersebut dan tampil saat identitas usaha dibuka kembali. (`REQ-F-AUD-004`)                                                                                              |
| `AC-SET-002` | **Given** Kasir atau pengguna tanpa hak mencoba mengubah identitas usaha, **when** permintaan mencapai backend, **then** backend menolak perubahan dan nilai yang tersimpan tidak berubah. (`REQ-F-AUD-004`, `CON-10`)                                                                                               |
| `AC-SET-003` | **Given** Pemilik berhasil mengubah identitas usaha, **when** perubahan disimpan, **then** audit mencatat pelaku, waktu, objek, jenis perubahan, serta nilai sebelum dan sesudah. (`REQ-F-AUD-004`, `CON-12`)                                                                                                        |
| `AC-SET-004` | **Given** jadwal backup harian tiba, **when** proses backup selesai, **then** data yang diwajibkan diekspor dan disimpan di object storage yang terpisah dari penyimpanan utama; proses hanya dicatat berhasil setelah artefak backup tersimpan dengan sukses. (`REQ-NFR-REL-02`, `REQ-NFR-MNT-02`, Decision Log #2) |
| `AC-SET-005` | **Given** backup harian berhasil, **when** kebijakan retensi dijalankan, **then** sistem mempertahankan backup selama 7 hari dan memakai jadwal pukul 02.00 WIB; timestamp audit proses tetap disimpan dalam UTC. (`REQ-NFR-REL-03`, `CON-13`, Decision Log #2)                                                      |
| `AC-SET-006` | **Given** prosedur pemulihan tersedia, **when** uji pemulihan dilakukan sebelum peluncuran, **then** backup dapat dipulihkan, pemeriksaan integritas dan health check lulus, serta target RPO maksimal 24 jam dan RTO maksimal 8 jam diuji dan dicatat. (`REQ-NFR-REL-04`, `REQ-NFR-MNT-02`, Decision Log #2)        |
| `AC-SET-007` | **Given** proses backup otomatis gagal dan kegagalan tercatat, **when** catatan kegagalan tersimpan, **then** SET menerbitkan satu peristiwa kegagalan untuk NTF; NTF mengirim notifikasi in-app kepada Pemilik dan retry peristiwa yang sama tidak menggandakan notifikasi. (`REQ-NFR-REL-07`, Decision Log #14)    |
| `AC-SET-008` | **Given** backup selesai atau gagal, **when** hasil proses ditulis, **then** catatan proses dapat ditelusuri dan prosedur ekspor serta pemulihannya tersedia bagi operator yang berwenang tanpa membuka kredensial penyimpanan. (`REQ-NFR-MNT-02`, `CON-12`)                                                         |

## Batas modul

- NTF memiliki penyajian notifikasi; SET mencatat dan menerbitkan peristiwa kegagalan backup.
- Backup dijalankan harian pukul 02.00 WIB, retensi 7 hari, object storage terpisah, RPO maksimal 24 jam, dan RTO maksimal 8 jam ([Decision Log #2](../../decision-log.md)).
- Gunakan paket gratis atau masa uji coba yang memenuhi kebutuhan. Upgrade berbayar tidak dilakukan tanpa persetujuan Pemilik ([Decision Log #10](../../decision-log.md)). Jika paket gratis tidak memenuhi pemisahan lokasi atau retensi, backup produksi belum dapat dinyatakan memenuhi kebijakan.
- Format Rupiah dan waktu WIB mengikuti aturan lintas sistem; pengguna tidak mengubah zona waktu atau mata uang melalui pengaturan.
- Pengaturan SET bersifat global sesuai cakupannya dan tidak diberi `business_unit_id` kecuali data identitas yang dikelola memang dimiliki unit tertentu (`CON-02`).
