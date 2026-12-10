# Audit (AUD) — Design

> Rancangan teknis pencatatan dan pemeriksaan jejak aktivitas. Aturan wajib lintas modul mengikuti Constitution.

## Tanggung jawab dan batas modul

AUD menerima peristiwa aktivitas penting dari modul pemilik operasi, menyimpannya sebagai log append-only, dan menyediakan pembacaan yang diizinkan bagi Pemilik. AUD tidak menjalankan perubahan bisnis dan tidak menjadi pemilik data transaksi, stok, kas, pengguna, maupun penutupan harian.

| Kolaborator                 | Tanggung jawab                                                                                         |
| --------------------------- | ------------------------------------------------------------------------------------------------------ |
| AUTH / USR                  | Menyediakan identitas aktor terautentikasi dan menegakkan peran Pemilik/Kasir.                         |
| SAL, CRD, FIN, PUR, INV, OPS | Mengirim peristiwa untuk perubahan penting pada domain masing-masing, termasuk koreksi dan pembatalan. |
| SYNC                        | Mengirim aktivitas sinkronisasi atau peninjauan konflik yang merupakan operasi penting.                |
| SET                         | Mengirim perubahan pengaturan penting apabila perubahan tersebut perlu ditelusuri.                     |

Modul bisnis tetap menjadi sumber kebenaran untuk keadaan domainnya. AUD menyimpan konteks yang diperlukan untuk menjawab siapa melakukan apa, kapan, dan terhadap data mana.

## Data dan pencatatan

Secara logis, setiap `audit_logs` memuat sekurang-kurangnya:

- identitas aktor dari konteks autentikasi server;
- waktu pencatatan server;
- jenis tindakan dan jenis/identitas objek terdampak;
- nilai sebelum dan sesudah apabila aktivitas mengubah data;
- alasan dan referensi objek asal untuk koreksi atau pembatalan bila berlaku.

Pencatatan dilakukan di sisi server. Waktu klien tidak dianggap sebagai waktu audit tepercaya. Log tidak menyimpan PIN, token autentikasi, atau rahasia kredensial. Perubahan historis dibuat sebagai aktivitas baru yang merujuk data asal.

## Integritas dan akses

- `audit_logs` bersifat append-only: jalur aplikasi biasa tidak menyediakan update atau delete.
- Penulisan log harus konsisten dengan keberhasilan operasi penting yang dicatat; operasi terkait tidak boleh meninggalkan perubahan bisnis berhasil tanpa jejak audit.
- Otorisasi baca diperiksa backend pada setiap permintaan. Pemilik dapat membaca riwayat; Kasir tidak memperoleh akses ke seluruh log.
- Log dapat difilter berdasarkan atribut yang tersedia pada kontrak API; aturan retensi, ekspor, dan format rincian payload belum ditetapkan di dokumen ini.
- Penyimpanan dan perubahan skema mengikuti migration yang terversi; perubahan harus dapat ditinjau dan diuji.

## Alur pencatatan

```mermaid
sequenceDiagram
    participant U as Pengguna
    participant B as Modul bisnis
    participant A as Layanan Audit
    participant DB as PostgreSQL

    U->>B: Minta perubahan penting
    B->>B: Otorisasi dan validasi
    B->>DB: Simpan perubahan domain
    B->>A: Catat aktor, tindakan, objek, perubahan, alasan
    A->>DB: Tambahkan audit log
    DB-->>B: Commit perubahan dan log
    B-->>U: Tampilkan hasil
```

Perubahan domain dan log harus berada dalam batas konsistensi yang menjamin keduanya berhasil atau gagal bersama. Mekanisme implementasinya ditentukan saat desain persistence dan kontrak antarmodul dirinci; dokumen ini tidak menetapkan teknologi event bus atau trigger tertentu.

## Batas dan risiko

- Peran dan akses endpoint harus selaras dengan kontrak API.
- Daftar field perubahan perlu dibatasi agar data sensitif tidak tersalin ke log.
- Retensi dan kebijakan ekspor log belum ditetapkan.
- Pengaturan identitas usaha dan stok minimum dimiliki SET dan Inventory; AUD hanya mencatat perubahannya bila relevan.
