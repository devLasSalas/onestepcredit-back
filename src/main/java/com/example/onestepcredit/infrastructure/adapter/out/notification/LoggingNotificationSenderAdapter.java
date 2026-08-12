package com.example.onestepcredit.infrastructure.adapter.out.notification;

import com.example.onestepcredit.application.port.out.NotificationSenderPort;
import com.example.onestepcredit.domain.model.Credit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "onestep.notifications",
        name = "enabled",
        havingValue = "false",
        matchIfMissing = true
)
public class LoggingNotificationSenderAdapter implements NotificationSenderPort {
    private static final Logger log =
            LoggerFactory.getLogger(LoggingNotificationSenderAdapter.class);

    private final CreditEmailComposer composer;

    public LoggingNotificationSenderAdapter(CreditEmailComposer composer) {
        this.composer = composer;
        log.info("Notificaciones en modo SIMULADO: los correos se escriben en el log. "
                + "Usa NOTIFICATIONS_ENABLED=true para enviarlos de verdad.");
    }

    @Override
    public void send(Credit credit, String recipient) {
        log.info("""

                        ===== CORREO SIMULADO =====
                        Para:    {}
                        Asunto:  {}

                        {}===========================""",
                recipient, composer.subject(credit), composer.textBody(credit));
    }
}
