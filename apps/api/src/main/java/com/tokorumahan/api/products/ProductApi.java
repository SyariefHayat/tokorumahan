package com.tokorumahan.api.products;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** API publik modul Product (PRD) untuk referensi produk & konversi satuan lintas modul. */
public interface ProductApi {

    /** Memastikan produk ada dan terikat pada {@code businessUnitId} yang diminta. */
    ProductSummary requireProductInBusinessUnit(UUID businessUnitId, long productId);

    /** Memastikan produk ada berdasarkan ID. */
    ProductSummary requireProduct(long productId);

    /** Mengembalikan daftar produk pada unit usaha tertentu (atau seluruh unit jika {@code null}). */
    List<ProductSummary> listProductsByBusinessUnit(UUID businessUnitId);

    /**
     * Mengonversi kuantitas dari {@code unitName} (satuan dasar atau satuan pembelian alternatif)
     * ke satuan dasar produk dengan skala 3 angka desimal (AC-PRD-002, Decision Log #4).
     */
    BigDecimal convertToBaseUnit(long productId, String unitName, BigDecimal quantity);
}
