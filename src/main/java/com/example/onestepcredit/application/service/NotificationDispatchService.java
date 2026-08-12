package com.example.onestepcredit.application.service;

import com.example.onestepcredit.application.port.in.ProcessPendingNotificationsUseCase;
import com.example.onestepcredit.application.port.out.CreditNotificationPort;
import com.example.onestepcredit.application.port.out.CreditRepositoryPort;
import com.example.onestepcredit.application.port.out.NotificationSenderPort;
import com.example.onestepcredit.domain.model.Credit;
import com.example.onestepcredit.domain.model.CreditNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Service
public class NotificationDispatchService implements ProcessPendingNotificationsUseCase {
    private static final Logger log = LoggerFactory.getLogger(NotificationDispatchService.class);

    private final CreditNotificationPort notificationPort;
    private final CreditRepositoryPort creditRepository;
    private final NotificationSenderPort sender;
    private final Clock clock;
    private final int batchSize;

    public NotificationDispatchService(
            CreditNotificationPort notificationPort,
            CreditRepositoryPort creditRepository,
            NotificationSenderPort sender,
            Clock clock,
            @Value("${onestep.notifications.batch-size:20}") int batchSize
    ) {
        this.notificationPort = notificationPort;
        this.creditRepository = creditRepository;
        this.sender = sender;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    @Override
    public DispatchResult processPending() {
        List<CreditNotification> pending = notificationPort.findPending(batchSize);
        if (pending.isEmpty()) {
            return DispatchResult.empty();
        }

        log.debug("Procesando {} notificaciones pendientes", pending.size());

        int sent = 0;
        int failed = 0;

        for (CreditNotification notification : pending) {
            if (deliver(notification)) {
                sent++;
            } else {
                failed++;
            }
        }

        log.info("Lote de notificaciones procesado: {} enviadas, {} fallidas", sent, failed);
        return new DispatchResult(pending.size(), sent, failed);
    }

    private boolean deliver(CreditNotification notification) {
        Optional<Credit> credit = creditRepository.findById(notification.creditId());

        if (credit.isEmpty()) {
            log.warn("La notificacion {} apunta a un credito inexistente ({}); se descarta",
                    notification.id(), notification.creditId());
            persist(notification.markFailed("El credito asociado ya no existe"), notification);
            return false;
        }

        try {
            sender.send(credit.get(), notification.recipient());
            persist(notification.markSent(clock.instant()), notification);

            log.info("Notificacion {} entregada a {} para el credito {}",
                    notification.id(), notification.recipient(), notification.creditId());
            return true;

        } catch (RuntimeException exception) {
            CreditNotification updated = notification.markFailed(exception.getMessage());
            persist(updated, notification);

            if (updated.isExhausted()) {
                log.error("Notificacion {} agotada tras {} intentos: {}",
                        notification.id(), updated.attempts(), exception.getMessage());
            } else {
                log.warn("Fallo el envio de la notificacion {} (intento {}/{}): {}",
                        notification.id(), updated.attempts(),
                        CreditNotification.MAX_ATTEMPTS, exception.getMessage());
            }
            return false;
        }
    }

    private void persist(CreditNotification updated, CreditNotification original) {
        try {
            notificationPort.update(updated);
            notificationPort.syncCreditNotificationStatus(updated.creditId(), updated);
        } catch (RuntimeException exception) {
            log.error("No se pudo actualizar el estado de la notificacion {}",
                    original.id(), exception);
        }
    }
}
