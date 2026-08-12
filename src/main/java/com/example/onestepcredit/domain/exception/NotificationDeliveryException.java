package com.example.onestepcredit.domain.exception;

public class NotificationDeliveryException extends DomainException {
    public NotificationDeliveryException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }

    public NotificationDeliveryException(String message) {
        super(message);
    }
}
