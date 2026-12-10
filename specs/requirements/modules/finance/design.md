# Finance (FIN) — Design

> Rancangan teknis ledger kas, kategori pergerakan, dan layanan keuangan. Pembukaan/penutupan harian dimiliki OPS.

## Tanggung jawab dan batas modul

FIN menjadi pemilik saldo kas per unit usaha dan catatan pergerakan kas. Setiap modul bisnis meminta FIN mencatat dampak kas melalui antarmuka publik; FIN tidak mengambil alih transaksi penjualan, piutang, pembelian persediaan, atau penutupan harian.

| Kolaborator | Tanggung jawab                                                                                        |
| ----------- | ----------------------------------------------------------------------------------------------------- |
| AUTH / USR  | Menyediakan aktor terautentikasi dan konteks peran untuk setiap perintah keuangan.                    |
| SAL         | Mengaitkan penerimaan tunai dengan penjualan yang berhasil.                                           |
| CRD         | Mengaitkan penerimaan pembayaran dengan bon dan unit asalnya.                                         |
| PUR / INV   | Mencatat pembayaran pembelian persediaan terpisah dari penerimaan stok.                               |
| OPS         | Menyediakan konteks tanggal operasional, saldo awal, rekonsiliasi kas fisik, dan ringkasan penutupan. |
| AUD         | Mencatat pengeluaran, penarikan, transfer, selisih, dan perubahan kas penting.                        |
| NTF         | Menyampaikan notifikasi pengeluaran baru kepada Pemilik di dalam aplikasi.                            |
| RPT         | Membaca agregat kas dan kategori pergerakan untuk laporan dengan batas akses yang sesuai.             |

Antarmodul memakai kontrak layanan; FIN tidak membaca tabel milik modul lain secara langsung. Referensi sumber menyimpan jenis dan ID transaksi asal.

## Model data dan ledger

Entitas logis; skema akhir ditentukan melalui migration:

| Entitas                        | Tanggung jawab                                                                                                                |
| ------------------------------ | ----------------------------------------------------------------------------------------------------------------------------- |
| `cash_accounts`                | Identitas akun kas per unit usaha dan saldo turunan dari pergerakan.                                                          |
| `cash_transactions`            | Ledger append-only untuk penerimaan dan pengeluaran, dengan aktor, waktu server, unit, jenis, jumlah, serta referensi sumber. |
| `expenses`                     | Rincian pengeluaran operasional dan keterangan; dapat dicatat Pemilik atau Kasir.                                             |
| `owner_withdrawals`            | Rincian penarikan rumah tangga oleh Pemilik.                                                                                  |
| `cash_transfers`               | Satu transfer dengan unit asal dan tujuan serta pasangan dampak debit/kredit.                                                 |
| `daily_operations` (milik OPS) | Menyimpan saldo awal, kas fisik, dan selisih penutupan; FIN menyediakan pergerakan kas untuk perhitungan OPS.                 |

Saldo dihitung dari saldo awal yang dicatat pada pembukaan operasional dan ledger untuk unit serta rentang operasional yang relevan. OPS memiliki pencatatan pembukaan dan penutupan; FIN menyediakan saldo/pergerakan sebagai data dasar dan tidak menghitung saldo awal dua kali. Setiap pergerakan mempunyai `business_unit_id`; transfer menghubungkan dua unit berbeda.

## Alur dan integritas

```mermaid
sequenceDiagram
    participant B as Modul bisnis
    participant F as Finance
    participant DB as PostgreSQL
    participant A as Audit
    participant N as Notification

    B->>F: Catat dampak kas + referensi sumber
    F->>F: Validasi aktor, unit, jumlah, dan kategori
    F->>DB: Simpan transaksi ledger
    F->>A: Catat aktivitas penting
    opt Pengeluaran baru
        F->>N: Terbitkan notifikasi untuk Pemilik
    end
    DB-->>B: Hasil commit
```

- Dampak kas yang menjadi bagian operasi bisnis harus atomik dengan operasi sumber sesuai CON-03. Perintah ber-ID yang sama saat dikirim ulang tidak boleh menggandakan ledger sesuai CON-08.
- Transfer membuat debit unit asal dan kredit unit tujuan dengan jumlah sama dalam satu operasi atomik. Kedua sisi tetap bertaut pada satu referensi transfer.
- Penerimaan penjualan tunai hanya sebesar pembayaran tunai; bagian bon tidak masuk kas sampai pembayaran CRD berhasil.
- Pembayaran piutang mencatat kas masuk dan merujuk pembayaran piutang pada unit asalnya; tidak membuat penjualan baru.
- Pembelian persediaan dan pengeluaran operasional memakai kategori berbeda. Penerimaan barang saja tidak mengurangi kas.
- `cash_transactions` append-only. Koreksi dilakukan dengan pergerakan pembalik/penyesuaian baru beserta alasan, aktor, dan referensi asal.
- Saldo tidak boleh tercampur lintas unit tanpa transfer yang tercatat.

## Hak akses dan ringkasan

| Operasi                                                 | Pemilik | Kasir |
| ------------------------------------------------------- | :-----: | :---: |
| Mencatat/melihat pengeluaran operasional sesuai cakupan |   Ya    |  Ya   |
| Mencatat penarikan rumah tangga                         |   Ya    | Tidak |
| Mencatat transfer antarunit                             |   Ya    | Tidak |
| Melihat laporan dan ringkasan keuangan lengkap          |   Ya    | Tidak |

Semua pemeriksaan dilakukan backend. FIN menyediakan saldo dan agregat terpisah untuk penerimaan, pengeluaran, penarikan, transfer, serta selisih kas. Laporan gabungan tidak memasukkan transfer internal sebagai pendapatan atau beban. OPS menggunakan pergerakan bertanggal untuk merekonsiliasi kas fisik; RPT menyajikan hasil sesuai hak akses.

## Antarmuka dan edge cases

Operasi API mengikuti kontrak OpenAPI; kelompok kemampuan meliputi pembacaan saldo/riwayat kas, pencatatan pengeluaran, penarikan Pemilik, dan transfer antarunit. Kontrak menetapkan route, skema, status, dan peran.

| Kondisi                                           | Perilaku                                                                                                        |
| ------------------------------------------------- | --------------------------------------------------------------------------------------------------------------- |
| Peran tidak diizinkan                             | Backend menolak tanpa membuat pergerakan.                                                                       |
| Unit pada referensi sumber berbeda                | Tolak perintah dan jangan mengubah ledger.                                                                      |
| Transfer asal/tujuan sama atau jumlah tidak valid | Tolak seluruh operasi; jangan buat satu sisi saja.                                                              |
| Penjualan bon tanpa pembayaran                    | Jangan membuat penerimaan kas untuk bagian bon.                                                                 |
| Pembayaran kulakan belum dicatat                  | Penerimaan stok tidak mengurangi kas.                                                                           |
| Retry perintah yang telah diproses                | Kembalikan hasil sebelumnya tanpa menggandakan pergerakan.                                                      |
| Notifikasi gagal setelah pengeluaran tersimpan    | Pengeluaran tetap tercatat; notifikasi tetap perlu ditampilkan/dicoba ulang tanpa membuat pengeluaran duplikat. |
| Koreksi transaksi kas                             | Tambahkan pergerakan koreksi beralasan yang merujuk transaksi asal.                                             |

## Batas dan keputusan terkait

- Aturan bisnis final tentang alokasi bon, penutupan harian, dan notifikasi pengeluaran tercantum pada bagian **Batas modul** di [Finance requirements](requirements.md).
- Target kinerja laporan dan API mengikuti [Decision Log #8](../../decision-log.md).
