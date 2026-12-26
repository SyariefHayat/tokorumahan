package com.tokorumahan.api.credit.domain;

public class CreditForbiddenException extends RuntimeException {

    public CreditForbiddenException(String message) {
        super(message);
    }
}
