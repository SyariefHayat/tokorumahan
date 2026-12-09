# Panduan Agen

Panduan kerja bersama untuk semua agen AI di repositori **Sistem Manajemen Toko Rumahan**. Berlaku untuk semua alat dan lingkungan pengembangan.

Dokumen ini hanya berisi **cara bekerja**. Aturan yang wajib dipatuhi ada di `specs/00-constitution.md` (ID `CON-xx`). Aturan tidak diulang di sini agar tidak ada dua sumber yang bisa berbeda.

## 1. Sumber Acuan

Baca sebelum menulis kode:

| Dokumen                    | Isi                                                                                                                                               |
| -------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| `specs/00-constitution.md` | Aturan wajib (`CON-01` s.d. `CON-16`): uang, unit usaha, transaksi, riwayat, persediaan, API, sinkronisasi, keamanan, waktu, migration, pengujian |
| `ARCHITECTURE.md`          | Stack teknologi, struktur proyek, layer backend, aturan dependensi antarmodul                                                                     |
| `specs/features/<modul>`   | Kebutuhan dan kriteria penerimaan tugas yang dikerjakan                                                                                           |
| `contracts/openapi.yaml`   | Kontrak API (acuan utama untuk endpoint, request, dan response)                                                                                   |

Kapan membaca apa:

- Setiap tugas: Constitution, `ARCHITECTURE.md`, dan spec fitur terkait.
- Tugas yang menyentuh API: tambah `contracts/openapi.yaml`.
- Keputusan yang belum final tercatat di `ARCHITECTURE.md` bagian 16. Jangan diasumsikan.

## 2. Cara Memulai dan Ruang Lingkup

- Kerjakan **satu spec per sesi**. Jangan menambah fitur, refactor, atau perubahan arsitektur di luar spec.
- Jangan mengasumsikan kebutuhan yang tidak terdokumentasi.
- Jika spec ambigu, atau dokumen saling bertentangan, **berhenti dan tanya**. Jangan memilih sendiri.
- Constitution tidak boleh disimpangi oleh agen. Penyimpangan hanya lewat ADR yang disetujui tim (Constitution bagian 7).
- Jangan memperkenalkan teknologi atau pola arsitektur baru tanpa persetujuan.
- Fitur di luar cakupan tercantum di SDD bagian 1.4 (mis. diskon, retur, QRIS). Jangan dikerjakan kecuali spec menyatakannya.

## 3. Alur Kerja

1. Baca acuan (bagian 1) dan pahami spec.
2. Jika API berubah: ubah `contracts/openapi.yaml` lebih dulu (`CON-07`).
3. Generate ulang interface backend (Spring) dan klien frontend (Orval + Zod). **Jangan edit kode hasil generate.**
4. Jika skema database berubah: buat migration Flyway baru (`CON-14`). Jangan ubah skema lewat dashboard Supabase.
5. Implementasikan backend dan frontend sesuai kontrak.
6. Tulis atau perbarui tes, lalu jalankan.
7. Buat laporan penyelesaian (bagian 8).

## 4. Panduan Backend

Detail layer dan dependensi ada di `ARCHITECTURE.md` bagian 3. Ringkasnya:

- Java + Spring Boot, _modular monolith_. Tiap modul memakai layer `domain`, `application`, `adapters`, `infrastructure`.
- Dependensi mengarah ke dalam: `infrastructure/adapters → application → domain`. `domain` tidak mengimpor Spring atau JPA.
- Logika bisnis ditaruh di `domain` atau `application`, **bukan** di controller atau repository.
- Antarmodul hanya lewat interface publik modul (mis. `InventoryApi`).
- Modul CRUD sederhana boleh lebih ringkas, tetapi aturan bisnis penting tidak boleh pindah ke controller atau repository.
- Buat package atau subfolder hanya bila dibutuhkan. Hindari abstraksi dan dependensi yang tidak perlu.

## 5. Panduan Frontend

Stack: React + TypeScript + Vite di `apps/web`, PWA offline-first (`ARCHITECTURE.md` bagian 3.1 dan 11).

- Struktur acuan: `components/`, `features/`, `hooks/`, `lib/`, `services/`, `types/`. Penamaan boleh disesuaikan tanpa mengubah teknologi.
- `.tsx` untuk komponen, `.ts` untuk file lain. Pemeriksaan tipe TypeScript harus lulus; hindari `any`.
- Panggilan API memakai klien Orval dan skema Zod hasil generate. Jangan menulis tipe atau fetch manual untuk endpoint yang sudah ada di OpenAPI.
- Komponen UI hanya untuk tampilan dan interaksi. Akses API dan IndexedDB lewat `services/` atau `hooks/`. Logika bisnis tidak ditaruh di komponen.
- Frontend tidak mengakses database langsung dan tidak menyimpan kredensial atau secret.
- Perhitungan di klien hanya untuk tampilan dan antrean offline. Backend tetap menjadi penentu (`CON-10`).
- Jangan simpan harga modal, laba, atau data keuangan terbatas pada sesi Kasir (`CON-10`).
- Jangan simpan PIN, dan jangan tulis PIN atau token ke console/log (`CON-11`).
- UI offline harus menampilkan status transaksi: tertunda, sedang dikirim, berhasil, atau gagal (`CON-09`). Jangan tampilkan berhasil sebelum server mengakui.
- Gunakan `client_uuid` yang sama untuk setiap retry (`CON-08`).
- Layar unlock saat sesi terkunci: hanya unlock dan logout yang boleh berjalan saat server membalas **423**.
- Tangani status error dengan pesan bahasa Indonesia yang jelas: 401, 403, 404, 409, 422, 423, 429.
- Antarmuka berbahasa Indonesia, responsif untuk HP Android dan laptop, dengan alur kasir yang ringkas.
- Format mata uang dan zona waktu hanya di lapisan presentasi (`CON-01`, `CON-13`).
- Jangan buat tombol "hapus" untuk transaksi. Sediakan pembatalan atau koreksi dengan alasan (`CON-04`).
- Jangan mengunci perilaku UI untuk keputusan yang belum final (mis. cara memilih bon yang dilunasi).

## 6. Pengujian

- Tambah atau perbarui tes untuk setiap perubahan perilaku, dan beri tag `REQ-ID` (`CON-15`).
- Cakupan tes transaksi mengikuti `CON-16`. Daftar skenario bisnis kritis ada di `ARCHITECTURE.md` bagian 14.
- Frontend: periksa tipe TypeScript, alur kasir di layar HP dan laptop, penyimpanan transaksi offline, dan retry/sinkronisasi.
- Jalankan tes dan pemeriksaan kualitas yang relevan sebelum melapor selesai.
- **Jangan klaim tes lulus jika belum benar-benar dijalankan.**
- Framework pengujian belum ditetapkan. Jangan memilih sendiri, tanyakan terlebih dahulu.

## 7. Git dan Keamanan Kerja

- **Jangan commit** `.env`, kredensial, token, atau private key.
- Gunakan **Conventional Commits**, satu perubahan logis per commit, tanpa perubahan yang tidak terkait.
- **Jangan membuat commit atau push** kecuali diminta secara eksplisit.

## 8. Laporan Penyelesaian

Setelah selesai, berikan laporan singkat berisi:

- Ringkasan perubahan.
- File yang dibuat, diubah, atau dihapus.
- Perintah tes/validasi yang dijalankan beserta hasilnya.
- `REQ-ID` dan `CON-xx` yang ditangani.
- Keterbatasan atau masalah yang belum selesai.
