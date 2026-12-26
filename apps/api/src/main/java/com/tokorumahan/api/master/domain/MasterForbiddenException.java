package com.tokorumahan.api.master.domain;

public class MasterForbiddenException extends RuntimeException {

    public MasterForbiddenException() {
        super("Fitur ini hanya untuk Pemilik.");
    }
}
