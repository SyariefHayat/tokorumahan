package com.tokorumahan.api.master.domain;

public class CategoryNotFoundException extends RuntimeException {

    public CategoryNotFoundException(long categoryId) {
        super("Kategori tidak ditemukan: " + categoryId);
    }
}
