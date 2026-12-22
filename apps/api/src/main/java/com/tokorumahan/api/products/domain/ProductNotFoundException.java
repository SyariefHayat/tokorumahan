package com.tokorumahan.api.products.domain;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long productId) {
        super("Produk tidak ditemukan: " + productId);
    }
}
