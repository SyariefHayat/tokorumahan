package com.tokorumahan.api.products;

import java.math.BigDecimal;

/** Definisi satuan pembelian alternatif produk beserta faktor konversi ke satuan dasar. */
public record ProductUnitDefinition(String unitName, BigDecimal factorToBase) {
}
