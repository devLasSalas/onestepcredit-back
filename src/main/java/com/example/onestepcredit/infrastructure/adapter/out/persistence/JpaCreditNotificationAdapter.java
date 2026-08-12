package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import com.example.onestepcredit.application.port.out.CreditNotificationPort;
import com.example.onestepcredit.domain.model.CreditNotification;
import com.example.onestepcredit.domain.model.NotificationStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class JpaCreditNotificationAdapter implements CreditNotificationPort {
    private final SpringDataCreditNotificationRepository repository;
    private final SpringDataCreditRepository creditRepository;

    public JpaCreditNotificationAdapter(
            SpringDataCreditNotificationRepository repository,
            SpringDataCreditRepository creditRepository
    ) {
        this.repository = repository;
        this.creditRepository = creditRepository;
    }

    @Override
    public CreditNotification enqueue(CreditNotification notification) {
        return toDomain(repository.save(toEntity(notification)));
    }

    @Override
    public List<CreditNotification> findPending(int limit) {
        return repository
                .findByStatusAndAttemptsLessThanOrderByCreatedAtAsc(
                        NotificationStatus.QUEUED,
                        CreditNotification.MAX_ATTEMPTS,
                        PageRequest.of(0, Math.max(1, limit))
                )
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public CreditNotification update(CreditNotification notification) {
        return toDomain(repository.save(toEntity(notification)));
    }

    @Override
    public void syncCreditNotificationStatus(UUID creditId, CreditNotification notification) {
        creditRepository.findById(creditId).ifPresent(credit -> {
            credit.setNotificationStatus(notification.status());
            creditRepository.save(credit);
        });
    }

    private CreditNotificationJpaEntity toEntity(CreditNotification notification) {
        return new CreditNotificationJpaEntity(
                notification.id(),
                notification.creditId(),
                notification.recipient(),
                notification.status(),
                notification.attempts(),
                notification.lastError(),
                notification.createdAt(),
                notification.sentAt()
        );
    }

    private CreditNotification toDomain(CreditNotificationJpaEntity entity) {
        return new CreditNotification(
                entity.getId(),
                entity.getCreditId(),
                entity.getRecipient(),
                entity.getStatus(),
                entity.getAttempts(),
                entity.getLastError(),
                entity.getCreatedAt(),
                entity.getSentAt()
        );
    }
}
