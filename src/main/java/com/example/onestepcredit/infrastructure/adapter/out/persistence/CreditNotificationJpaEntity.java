package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import com.example.onestepcredit.domain.model.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "credit_notifications",
        indexes = {
                @Index(name = "idx_notifications_status", columnList = "status"),
                @Index(name = "idx_notifications_credit", columnList = "credit_id")
        }
)
public class CreditNotificationJpaEntity {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "credit_id", nullable = false)
    private UUID creditId;

    @Column(name = "recipient", nullable = false, length = 160)
    private String recipient;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private NotificationStatus status;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected CreditNotificationJpaEntity() {
    }

    public CreditNotificationJpaEntity(
            UUID id,
            UUID creditId,
            String recipient,
            NotificationStatus status,
            int attempts,
            String lastError,
            Instant createdAt,
            Instant sentAt
    ) {
        this.id = id;
        this.creditId = creditId;
        this.recipient = recipient;
        this.status = status;
        this.attempts = attempts;
        this.lastError = lastError;
        this.createdAt = createdAt;
        this.sentAt = sentAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCreditId() {
        return creditId;
    }

    public String getRecipient() {
        return recipient;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
