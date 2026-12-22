package com.tokorumahan.api.products.domain;

public class ProductNotFoundException extends com.tokorumahan.api.products.ProductNotFoundException {

    public ProductNotFoundException(long productId) {
        super(productId);
    }
}
