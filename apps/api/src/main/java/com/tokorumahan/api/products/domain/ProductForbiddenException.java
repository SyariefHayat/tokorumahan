package com.tokorumahan.api.products.domain;

public class ProductForbiddenException extends RuntimeException {

    public ProductForbiddenException() {
        super("Fitur ini hanya untuk Pemilik.");
    }
}
