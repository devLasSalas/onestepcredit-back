package com.example.onestepcredit.infrastructure.adapter.in.scheduler;

import com.example.onestepcredit.application.port.in.ProcessPendingNotificationsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationScheduler {
    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);

    private final ProcessPendingNotificationsUseCase processPendingNotifications;

    public NotificationScheduler(ProcessPendingNotificationsUseCase processPendingNotifications) {
        this.processPendingNotifications = processPendingNotifications;
    }

    @Scheduled(
            fixedDelayString = "${onestep.notifications.poll-interval-ms:15000}",
            initialDelayString = "${onestep.notifications.initial-delay-ms:10000}"
    )
    public void dispatchPendingNotifications() {
        try {
            ProcessPendingNotificationsUseCase.DispatchResult result =
                    processPendingNotifications.processPending();

            if (!result.isEmpty()) {
                log.debug("Pasada del planificador: {}", result);
            }
        } catch (RuntimeException exception) {
            log.error("Fallo la pasada del planificador de notificaciones", exception);
        }
    }
}
