# Notifications (NTF) — Design

> Rancangan penerimaan peristiwa domain, persistensi notifikasi aplikasi, penerima, dan status baca.

## Tanggung jawab dan batas modul

NTF menerima peristiwa dari modul pemilik bisnis, menyimpan notifikasi yang ditujukan kepada Pemilik, menyajikan daftar notifikasi, dan mencatat status baca per pengguna. NTF tidak mengubah stok, pengeluaran, atau hasil operasi backup.

| Produsen    | Peristiwa                                                | Perilaku NTF                                                                                                             |
| ----------- | -------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------ |
| INV         | Stok produk mencapai nol setelah perubahan stok berhasil | Buat notifikasi stok habis untuk Pemilik.                                                                                |
| FIN         | Pengeluaran baru berhasil dicatat                        | Buat notifikasi pengeluaran untuk Pemilik.                                                                               |
| SET / INFRA | Proses backup otomatis berakhir gagal                    | Buat notifikasi in-app untuk Pemilik pada setiap proses gagal yang tercatat ([Decision Log #14](../../decision-log.md)). |

Produsen tidak bergantung pada NTF; NTF mendengarkan event dan tidak mengakses tabel domain produsen secara langsung.

## Model data

Entitas logis berikut mengikuti skema migration terversi:

| Entitas              | Tanggung jawab                                                                                                            |
| -------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| `notifications`      | Jenis notifikasi, waktu server, unit usaha bila relevan, referensi sumber, ringkasan untuk UI, dan penerima/target peran. |
| `notification_reads` | Status baca untuk pasangan notifikasi dan pengguna; pengguna berbeda memiliki status independen.                          |

Setiap notifikasi memiliki ID sumber/peristiwa agar pemrosesan ulang event yang sama tidak membuat salinan notifikasi. Notifikasi menyimpan referensi ke data bisnis, bukan salinan lengkap isi sensitifnya. Timestamp dibuat server-side.

## Alur peristiwa dan baca

```mermaid
sequenceDiagram
    participant INV as Inventory / Finance
    participant EVT as Event domain
    participant NTF as Notifications
    participant DB as PostgreSQL
    participant O as Pemilik

    INV->>EVT: Terbitkan event setelah operasi berhasil
    EVT->>NTF: Kirim event stok habis / pengeluaran baru
    NTF->>DB: Simpan notifikasi untuk Pemilik
    O->>NTF: Ambil daftar notifikasi
    NTF->>DB: Baca notifikasi + status baca pengguna
    NTF-->>O: Kembalikan daftar dan status baca
    O->>NTF: Tandai notifikasi dibaca
    NTF->>DB: Simpan status baca pengguna
```

- Event pengeluaran dibuat hanya setelah FIN berhasil menyimpan pengeluaran.
- Event stok habis dibuat saat kuantitas stok berubah hingga nol; produk stok rendah tetap ditampilkan melalui Inventory.
- Notifikasi dalam aplikasi tersedia bagi Pemilik. Status baca disimpan per pengguna, tidak mengubah atau menutup notifikasi untuk pengguna Pemilik lain.
- Bila event yang sama diproses ulang, identitas event dipakai untuk menghindari duplikasi notifikasi.
- Jika sumber bisnis gagal, NTF tidak boleh menghasilkan pesan bahwa operasi berhasil.

## Hak akses dan privasi

- Backend memeriksa sesi dan penerima pada setiap permintaan daftar/baca.
- Pemilik dapat membaca notifikasi yang dialamatkan kepada peran/pengguna Pemilik.
- Kasir tidak menerima notifikasi stok habis atau pengeluaran baru dan tidak dapat membaca notifikasi Pemilik.
- Payload hanya memuat ringkasan dan referensi yang diperlukan untuk membuka fungsi terkait; data keuangan terbatas tidak disertakan kepada Kasir.
- Notifikasi hanya ada di dalam aplikasi. Push notification, SMS, email, dan kanal eksternal lain tidak digunakan.

## API dan edge cases

Operasi API mengikuti kontrak: `GET /notifications` untuk daftar notifikasi dan `POST /notifications/{id}/read` untuk status baca. Pengguna hanya mengubah status baca miliknya; kontrak menentukan struktur respons dan paginasi.

| Kondisi                                    | Perilaku                                                                                                  |
| ------------------------------------------ | --------------------------------------------------------------------------------------------------------- |
| Pengeluaran gagal disimpan                 | Jangan buat notifikasi pengeluaran baru.                                                                  |
| Stok masih di atas nol atau sekadar rendah | Jangan buat notifikasi stok habis; Inventory tetap menampilkan stok rendah.                               |
| Event sumber diterima ulang                | Jangan gandakan notifikasi untuk event yang sama.                                                         |
| Kasir meminta notifikasi Pemilik           | Tolak atau kembalikan daftar kosong sesuai kontrak; jangan bocorkan keberadaan data.                      |
| Pemilik menandai notifikasi dibaca         | Ubah status baca hanya untuk pengguna yang sedang login.                                                  |
| Penerima membaca dari perangkat lain       | Tampilkan status baca pengguna yang sama setelah data tersinkron.                                         |
| Backup gagal tercatat                      | Buat notifikasi in-app kepada Pemilik; konfigurasi jadwal/retensi backup tidak berubah karena notifikasi. |

## Batas dan keputusan terkait

- Penerima stok habis dan pengeluaran ditetapkan hanya Pemilik; kanal in-app mengikuti [Decision Log #7](../../decision-log.md).
- Notifikasi kegagalan backup mengikuti [Decision Log #14](../../decision-log.md). Jadwal harian pukul 02.00 WIB, retensi 7 hari, object storage terpisah, RPO maksimal 24 jam, dan RTO maksimal 8 jam ditetapkan di [Decision Log #2](../../decision-log.md). Penyedia dipilih saat implementasi memakai paket gratis/masa uji coba; upgrade berbayar memerlukan persetujuan Pemilik sesuai [Decision Log #10](../../decision-log.md).
- Retensi notifikasi dan kebijakan pengarsipan belum diputuskan.
