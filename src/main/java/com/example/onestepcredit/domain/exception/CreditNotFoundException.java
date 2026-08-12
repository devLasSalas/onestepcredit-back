package com.example.onestepcredit.domain.exception;

import java.util.UUID;

public class CreditNotFoundException extends DomainException {
    public CreditNotFoundException(UUID id) {
        super("No existe un credito con el identificador " + id);
    }
}
