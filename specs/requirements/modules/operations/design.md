# Operations (OPS) — Design

> Rancangan status operasional harian, ringkasan, penutupan, dan koreksi setelah penutupan.

## Tanggung jawab dan batas modul

OPS menyimpan status buka/tutup per tanggal bisnis dan unit usaha, saldo awal, saldo fisik, selisih, serta snapshot ringkasan penutupan. OPS tidak memiliki ledger kas, transaksi penjualan, piutang, atau stok; layanan pemilik data menyediakan ringkasan yang diperlukan.

| Kolaborator | Tanggung jawab                                                                                |
| ----------- | --------------------------------------------------------------------------------------------- |
| AUTH / USR  | Identitas aktor, status sesi, dan pemeriksaan izin Pemilik/pengguna berwenang.                |
| FIN         | Saldo dan pergerakan kas per unit, termasuk penerimaan, pengeluaran, penarikan, dan transfer. |
| SAL / CRD   | Transaksi penjualan, pembayaran tunai/bon, dan ringkasan piutang/pembayaran.                  |
| INV / PUR   | Ringkasan stok dan aktivitas persediaan/kulakan.                                              |
| SYNC        | Jumlah serta status transaksi yang belum tersinkron untuk peringatan penutupan.               |
| AUD         | Jejak pembukaan, penutupan, selisih, serta koreksi setelah penutupan.                         |
| RPT         | Membaca riwayat operasional/rekap sesuai hak akses laporan.                                   |

OPS meminta data melalui antarmuka publik tiap modul dan tidak membaca tabel domain lain secara langsung.

## Data dan status

Entitas logis `daily_operations` menyimpan unit usaha, tanggal bisnis, status (`OPEN`, `CLOSED`, atau `NON_OPERATIONAL`), waktu/aktor pembukaan, saldo awal, data rekap, kas fisik, selisih, waktu/aktor penutupan, dan riwayat koreksi. Skema final dibuat melalui migration terversi.

Satu unit usaha memiliki paling banyak satu catatan operasional untuk tanggal bisnis yang sama. Unit lain tetap dapat memiliki siklus operasional terpisah. Tanggal bisnis dihitung menggunakan zona waktu bisnis; timestamp disimpan UTC dan ditampilkan WIB. Batas kunci/constraint persis ditetapkan pada desain persistence.

```mermaid
stateDiagram-v2
    [*] --> OPEN: Pemilik membuka
    [*] --> NON_OPERATIONAL: Pemilik menandai tidak beroperasi
    OPEN --> CLOSED: rekap ditinjau dan penutupan dikonfirmasi
    CLOSED --> CLOSED: koreksi hari sebelumnya tercatat
```

Koreksi tidak mengembalikan status tertutup menjadi terbuka dan tidak mengganti snapshot lama tanpa jejak; koreksi adalah catatan tambahan yang menautkan nilai sebelum/sesudah ke penutupan asal.

## Alur pembukaan, rekap, dan penutupan

```mermaid
sequenceDiagram
    participant O as Pemilik
    participant OPS as Operations
    participant FIN as Finance
    participant BIZ as SAL / CRD / INV
    participant SYNC as Sync
    participant AUD as Audit

    O->>OPS: Buka unit + masukkan saldo awal
    OPS->>OPS: Simpan aktor/waktu server/tanggal bisnis
    OPS->>AUD: Catat pembukaan
    O->>OPS: Minta ringkasan penutupan
    OPS->>FIN: Ambil saldo dan pergerakan kas
    OPS->>BIZ: Ambil ringkasan transaksi, bon, dan stok
    OPS->>SYNC: Ambil jumlah transaksi tertunda
    OPS-->>O: Tampilkan rekap dan peringatan sinkronisasi
    O->>OPS: Masukkan kas fisik + alasan selisih bila ada
    O->>OPS: Tinjau dan konfirmasi
    OPS->>OPS: Simpan penutupan/selisih
    OPS->>AUD: Catat penutupan
    OPS-->>O: Penutupan tersimpan
```

Pemilik dapat menutup kapan saja setelah rekap selesai dan ditinjau. Jika terdapat transaksi belum tersinkron, OPS menampilkan peringatan serta jumlahnya; dokumen kebutuhan tidak menyatakan penutupan harus diblokir. Nilai saldo awal menjadi titik awal rekap dan tidak boleh dihitung ganda dengan saldo/pergerakan FIN.

## Rekonsiliasi dan koreksi

- Kas seharusnya dihitung dari saldo awal dan komponen penerimaan/pengeluaran yang ditetapkan requirement, dalam unit serta tanggal bisnis yang sama.
- Kas fisik dicatat terpisah per unit. OPS menyimpan hasil perbandingan dan meminta alasan saat terdapat selisih.
- Ringkasan sebelum konfirmasi mencakup transaksi, kas, bon, pengeluaran, dan stok. Data tertunda diberi label/peringatan terpisah dari data yang telah diakui server.
- Hari non-operasional tidak membuat transaksi penjualan dan tidak diperlakukan sebagai penutupan dengan aktivitas palsu.
- Koreksi hari yang telah ditutup memuat nilai lama/baru, aktor, waktu server, alasan, dan referensi penutupan asal. Koreksi menambah jejak dan tidak menghapus data.
- Koreksi data operasional hari sebelumnya hanya dapat dilakukan Pemilik. Backend menolak permintaan Kasir; izin koreksi ini terpisah dari kewenangan koreksi transaksi penjualan ([Decision Log #12](../../decision-log.md)).

## API dan edge cases

Kelompok operasi mengikuti kontrak OpenAPI: daftar operasional, pembukaan, penandaan hari non-operasional, ringkasan penutupan, penutupan, dan koreksi penutupan. Route, payload, response, serta `x-roles` kontraktual ditetapkan pada spesifikasi API.

| Kondisi                                                                                             | Perilaku                                                                      |
| --------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------- |
| Aktor bukan Pemilik membuka/menutup, menandai hari non-operasional, atau mengoreksi hari sebelumnya | Tolak di backend tanpa mengubah status/riwayat.                               |
| Hari sudah dibuka untuk unit dan tanggal yang sama                                                  | Tolak pembukaan duplikat; tampilkan operasional yang ada.                     |
| Unit lain memiliki status berbeda                                                                   | Proses hanya unit yang diminta; jangan menggabungkan status.                  |
| Selisih kas tanpa alasan                                                                            | Tolak konfirmasi penutupan.                                                   |
| Ringkasan mengandung transaksi tertunda                                                             | Tampilkan jumlah dan peringatan; jangan klaim data tersebut sudah tersinkron. |
| Gagal menyimpan penutupan                                                                           | Pertahankan status sebelumnya dan jangan tampilkan penutupan berhasil.        |
| Koreksi tidak memiliki alasan atau aktor                                                            | Tolak; jangan ubah penutupan asal.                                            |

## Batas dan keputusan terkait

- Pemilik dapat menutup kapan saja setelah rekap selesai dan ditinjau ([Decision Log #6](../../decision-log.md)).
- Penanganan kas serta transfer mengikuti [Finance](../finance/requirements.md).
- Koreksi hari sebelumnya hanya oleh Pemilik; kontrak API harus mencerminkan peran tersebut melalui `x-roles` ([Decision Log #12](../../decision-log.md)).
