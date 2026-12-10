# Settings (SET) — Design

> Rancangan pengaturan identitas usaha, pencatatan backup, ekspor, pemulihan, dan notifikasi kegagalan.

## Tanggung jawab dan batas modul

SET menyediakan identitas usaha untuk ditampilkan aplikasi, menjaga kebijakan dan catatan proses backup, serta mendokumentasikan alur pemulihan. SET tidak memiliki ledger audit atau penyajian notifikasi.

| Data/kapabilitas                | Pemilik     | Tanggung jawab SET                                                                                                          |
| ------------------------------- | ----------- | --------------------------------------------------------------------------------------------------------------------------- |
| Nama unit, alamat, nomor kontak | SET         | Menyimpan nilai identitas yang boleh dikelola Pemilik dan menyediakan nilainya kepada fitur yang berwenang.                 |
| Audit perubahan pengaturan      | AUD         | Merekam aktor, waktu, objek, jenis perubahan, dan nilai sebelum/sesudah. SET meminta pencatatan setelah perubahan berhasil. |
| Backup dan status proses        | SET / INFRA | Menjalankan atau mengorkestrasi ekspor backup, menyimpan hasilnya, dan menerbitkan peristiwa kegagalan.                     |
| Notifikasi kegagalan            | NTF         | Membuat dan menyajikan notifikasi kepada Pemilik setelah menerima peristiwa dari SET.                                       |

## Model data logis

| Entitas        | Isi dan batas                                                                                                                                                                                                                             |
| -------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `app_settings` | Pengaturan sistem global tidak membawa `business_unit_id`. Nilai identitas yang dimiliki unit tertentu harus terhubung ke `business_unit_id`; bila disimpan pada tabel yang sama, cakupan global dan per-unit dibedakan secara eksplisit. |
| `backup_logs`  | Catatan tiap proses: identitas proses, waktu mulai/selesai, hasil, ringkasan kegagalan bila ada, dan referensi artefak/lokasi backup tanpa menyimpan kredensial. Nama tabel mengikuti skema yang dikelola migration.                      |

Skema fisik dan constraint ditetapkan melalui migration. Riwayat audit disimpan oleh AUD, bukan ditimpa di `app_settings`.

## Perubahan identitas usaha

1. Pemilik memilih unit usaha dan mengirim perubahan identitas lewat API.
2. Backend memeriksa sesi, peran Pemilik, dan validitas nilai pada setiap permintaan.
3. SET menyimpan perubahan; operasi gagal tidak mengubah nilai lama.
4. Setelah berhasil, perubahan diteruskan ke AUD dengan nilai sebelum dan sesudah.
5. Fitur yang menampilkan identitas membaca nilai yang tersimpan dari backend.

Kasir dan pengguna tanpa hak tidak dapat mengubah pengaturan. UI menyembunyikan kendali yang tidak berhak dipakai, tetapi keputusan akses tetap ditegakkan backend (`CON-10`).

## Alur backup

```mermaid
sequenceDiagram
    participant JOB as Scheduler backup
    participant DB as PostgreSQL utama
    participant OBJ as Object storage terpisah
    participant SET as Settings / backup_logs
    participant NTF as Notifications

    JOB->>DB: Ekspor snapshot database
    JOB->>OBJ: Simpan artefak backup
    alt Ekspor dan penyimpanan berhasil
        JOB->>SET: Catat proses berhasil dan referensi artefak
    else Proses gagal
        JOB->>SET: Catat proses gagal dan ringkasan penyebab
        SET->>NTF: Terbitkan event backup gagal setelah catatan tersimpan
    end
```

- Scheduler menjalankan backup setiap hari pukul 02.00 WIB. Timestamp proses dicatat sebagai UTC (`CON-13`).
- Backup berisi data produk, transaksi, piutang, persediaan, kas, dan audit log; set data pendukung yang diperlukan agar pemulihan konsisten ikut diekspor.
- Artefak ditempatkan di object storage yang berbeda dari penyimpanan utama. Proses baru berstatus berhasil setelah ekspor dan penyimpanan selesai.
- Retensi adalah 7 hari. Backup yang sudah kedaluwarsa tidak digunakan untuk pemulihan; catatan proses tetap mengikuti kebutuhan audit dan kebijakan retensi audit.
- Penyedia object storage dipilih saat implementasi dari paket gratis/masa uji coba yang memenuhi lokasi terpisah dan retensi. Upgrade berbayar membutuhkan persetujuan Pemilik ([Decision Log #10](../../decision-log.md)).
- Kredensial akses dibatasi pada job yang memerlukan dan tidak disimpan di repositori atau log.
- `backup_logs` adalah sumber status proses. Kegagalan yang berhasil dicatat menerbitkan event kepada NTF sesuai [Decision Log #14](../../decision-log.md); event memiliki identitas stabil agar retry tidak menggandakan notifikasi.

## Prosedur pemulihan

1. Operator berwenang menyiapkan PostgreSQL pengganti dan memilih backup valid terbaru.
2. Pulihkan snapshot tanpa menimpa database aktif sebelum pemulihan diverifikasi.
3. Jalankan pemeriksaan constraint, relasi, jumlah data, dan health check backend.
4. Catat hasil pemulihan dan waktu pemulihan; verifikasi kehilangan data tidak melewati RPO maksimal 24 jam dan pemulihan selesai dalam RTO maksimal 8 jam.
5. Arahkan backend ke database hasil pemulihan hanya setelah verifikasi lulus, lalu jalankan pemeriksaan transaksi.
6. Simpan prosedur dan bukti uji restore; lakukan uji pemulihan sebelum peluncuran.

## Hak akses dan privasi

- Hanya Pemilik dapat mengubah identitas usaha. Backend memeriksa otorisasi; perubahan dicatat AUD.
- Kredensial object storage tidak dikembalikan ke klien dan tidak dicatat ke log.
- Backup mencakup data sensitif operasional dan hanya dapat diakses job backup serta operator yang berwenang.
- Setiap perubahan backup atau restore yang berdampak pada data operasional harus dapat ditelusuri; pemulihan tidak menghapus catatan proses sebelumnya.

## Edge cases

| Kondisi                                                         | Perilaku                                                                                             |
| --------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| Pengguna bukan Pemilik mengubah identitas                       | Tolak permintaan di backend; pertahankan nilai sebelumnya.                                           |
| Ekspor database gagal                                           | Catat proses gagal, jangan menandainya berhasil, lalu terbitkan event untuk NTF.                     |
| Object storage tidak tersedia atau unggahan gagal               | Catat proses gagal; artefak parsial tidak dianggap backup valid.                                     |
| Event kegagalan dikirim ulang                                   | Pertahankan ID event yang sama agar NTF memprosesnya idempoten.                                      |
| Backup tidak dapat dipulihkan atau gagal pemeriksaan integritas | Jangan arahkan trafik ke database hasil pemulihan; pilih backup valid lain dan catat hasil uji.      |
| Paket gratis tidak memenuhi lokasi terpisah atau retensi        | Jangan mengklaim kebijakan backup terpenuhi; minta keputusan Pemilik sebelum memakai paket berbayar. |

## API dan konfigurasi

Kontrak API mengikuti `contracts/openapi.yaml`; endpoint pengaturan, backup, atau pemulihan tidak boleh ditambahkan hanya berdasarkan dokumen desain ini. Nilai jadwal dan retensi mengikuti [Decision Log #2](../../decision-log.md), sedangkan penyedia/paket mengikuti [Decision Log #10](../../decision-log.md).
