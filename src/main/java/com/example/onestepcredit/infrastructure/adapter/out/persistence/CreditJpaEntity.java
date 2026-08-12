package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import com.example.onestepcredit.domain.model.CreditStatus;
import com.example.onestepcredit.domain.model.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "credits",
        indexes = {
                @Index(name = "idx_credits_created_at", columnList = "created_at"),
                @Index(name = "idx_credits_amount", columnList = "amount"),
                @Index(name = "idx_credits_client_document", columnList = "client_document")
        }
)
public class CreditJpaEntity {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "client_name", nullable = false, length = 80)
    private String clientName;

    @Column(name = "client_document", nullable = false, length = 15)
    private String clientDocument;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRate;

    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Column(name = "commercial_name", nullable = false, length = 80)
    private String commercialName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CreditStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_status", nullable = false, length = 20)
    private NotificationStatus notificationStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CreditJpaEntity() {
    }

    public CreditJpaEntity(
            UUID id,
            String clientName,
            String clientDocument,
            BigDecimal amount,
            BigDecimal interestRate,
            int termMonths,
            String commercialName,
            CreditStatus status,
            NotificationStatus notificationStatus,
            Instant createdAt
    ) {
        this.id = id;
        this.clientName = clientName;
        this.clientDocument = clientDocument;
        this.amount = amount;
        this.interestRate = interestRate;
        this.termMonths = termMonths;
        this.commercialName = commercialName;
        this.status = status;
        this.notificationStatus = notificationStatus;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getClientName() {
        return clientName;
    }

    public String getClientDocument() {
        return clientDocument;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public String getCommercialName() {
        return commercialName;
    }

    public CreditStatus getStatus() {
        return status;
    }

    public NotificationStatus getNotificationStatus() {
        return notificationStatus;
    }

    public void setNotificationStatus(NotificationStatus notificationStatus) {
        this.notificationStatus = notificationStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
