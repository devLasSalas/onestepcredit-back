package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import com.example.onestepcredit.domain.model.NotificationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataCreditNotificationRepository
        extends JpaRepository<CreditNotificationJpaEntity, UUID> {
    List<CreditNotificationJpaEntity> findByStatusAndAttemptsLessThanOrderByCreatedAtAsc(
            NotificationStatus status, int maxAttempts, Pageable pageable);
}
