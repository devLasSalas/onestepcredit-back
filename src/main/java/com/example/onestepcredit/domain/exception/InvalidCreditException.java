package com.example.onestepcredit.domain.exception;

public class InvalidCreditException extends DomainException {
    private final String field;

    public InvalidCreditException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
