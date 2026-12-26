package com.tokorumahan.api.sales;

/**
 * Ringkasan penjualan selesai untuk satu unit usaha pada satu tanggal bisnis WIB,
 * dipakai lintas modul oleh OPS (ringkasan penutupan harian) dan RPT.
 */
public record DailySalesSummary(
        int transactionCount,
        long totalSales,
        long cashSales,
        long bonCreated) {

    public static DailySalesSummary empty() {
        return new DailySalesSummary(0, 0L, 0L, 0L);
    }
}
