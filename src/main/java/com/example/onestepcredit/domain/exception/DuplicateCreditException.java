package com.example.onestepcredit.domain.exception;

public class DuplicateCreditException extends DomainException {
    public DuplicateCreditException(String document) {
        super("Ya se registro un credito identico para el documento " + document
                + " hace unos instantes.");
    }
}
