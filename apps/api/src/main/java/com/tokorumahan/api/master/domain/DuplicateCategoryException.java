package com.tokorumahan.api.master.domain;

public class DuplicateCategoryException extends RuntimeException {

    public DuplicateCategoryException(String name) {
        super("Kategori \"" + name + "\" sudah terdaftar pada unit usaha ini.");
    }
}
