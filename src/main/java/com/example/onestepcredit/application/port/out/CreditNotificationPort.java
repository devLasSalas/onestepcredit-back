package com.example.onestepcredit.application.port.out;

import com.example.onestepcredit.domain.model.CreditNotification;

import java.util.List;
import java.util.UUID;

public interface CreditNotificationPort {
    CreditNotification enqueue(CreditNotification notification);

    List<CreditNotification> findPending(int limit);

    CreditNotification update(CreditNotification notification);

    void syncCreditNotificationStatus(UUID creditId, CreditNotification notification);
}
