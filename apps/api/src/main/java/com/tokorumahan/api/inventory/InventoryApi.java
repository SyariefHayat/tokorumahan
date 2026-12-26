package com.tokorumahan.api.inventory;

import java.util.List;
import java.util.UUID;

/**
 * API publik modul Inventory (INV) sebagai sumber kebenaran saldo stok per unit dan batch.
 * Digunakan lintas modul oleh PUR (penerimaan kulakan), SAL (alokasi/pembatalan penjualan), OPS, dan SYNC.
 */
public interface InventoryApi {

    /**
     * Menerima barang masuk ke unit & produk tertentu, membuat batch baru dengan snapshot modal & harga jual,
     * dan menulis ledger stock_movements secara atomik (AC-INV-002, AC-INV-003, AC-INV-004).
     */
    InventoryBatchSummary receiveStock(ReceiveStockCommand command);

    /**
     * Mengalokasikan pengeluaran stok dari batch fisik pilihan ({@code preferredBatchId}) atau batch tersedia,
     * mencatat stock_movements, dan mengembalikan rincian batch aktual beserta HPP & harga jual (AC-INV-005, AC-INV-006).
     * Bila {@code allowDeficit = true} (konflik offline sync), defisit dicatat pada batch defisit dan memicu review flag.
     */
    List<BatchAllocation> allocateStock(AllocateStockCommand command);

    /**
     * Membalikkan dampak stok dari pembatalan penjualan sesuai batch alokasi asal dan menulis movement {@code sale_cancel}.
     */
    void reverseSaleAllocation(ReverseSaleAllocationCommand command);

    /** Mengembalikan daftar batch milik produk tertentu. */
    List<InventoryBatchSummary> listProductBatches(long productId, boolean onlyRemaining);

    /** Menghitung jumlah produk pada satu unit usaha yang berstatus stok menipis atau habis (OPS-005). */
    int countLowOrEmptyStock(UUID businessUnitId);
}
