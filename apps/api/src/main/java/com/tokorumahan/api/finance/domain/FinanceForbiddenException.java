package com.tokorumahan.api.finance.domain;

public class FinanceForbiddenException extends RuntimeException {

    public FinanceForbiddenException(String message) {
        super(message);
    }
}
