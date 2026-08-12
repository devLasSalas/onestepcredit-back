package com.example.onestepcredit.domain.exception;

public class InvalidCredentialsException extends DomainException {
    public InvalidCredentialsException() {
        super("Correo o contrasena incorrectos.");
    }
}
