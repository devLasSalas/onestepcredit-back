package com.example.onestepcredit.domain.model;

import java.time.Instant;
import java.util.UUID;

public record CreditNotification(
        UUID id,
        UUID creditId,
        String recipient,
        NotificationStatus status,
        int attempts,
        String lastError,
        Instant createdAt,
        Instant sentAt
) {
    public static final int MAX_ATTEMPTS = 5;

    public static CreditNotification queue(UUID creditId, String recipient, Instant createdAt) {
        return new CreditNotification(
                UUID.randomUUID(),
                creditId,
                recipient,
                NotificationStatus.QUEUED,
                0,
                null,
                createdAt,
                null
        );
    }

    public CreditNotification markSent(Instant sentAt) {
        return new CreditNotification(id, creditId, recipient, NotificationStatus.SENT,
                attempts + 1, null, createdAt, sentAt);
    }

    public CreditNotification markFailed(String error) {
        int nextAttempts = attempts + 1;
        NotificationStatus nextStatus = nextAttempts >= MAX_ATTEMPTS
                ? NotificationStatus.FAILED
                : NotificationStatus.QUEUED;
        String trimmedError = error == null ? null
                : error.substring(0, Math.min(error.length(), 500));
        return new CreditNotification(id, creditId, recipient, nextStatus,
                nextAttempts, trimmedError, createdAt, null);
    }

    public boolean isExhausted() {
        return attempts >= MAX_ATTEMPTS;
    }
}
