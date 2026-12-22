package com.tokorumahan.api.products;

/** Exception publik modul Product saat produk tidak ditemukan atau tidak sesuai unit usaha. */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long productId) {
        super("Produk tidak ditemukan: " + productId);
    }

    public ProductNotFoundException(String message) {
        super(message);
    }
}
