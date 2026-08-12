package com.example.onestepcredit.infrastructure.adapter.out.notification;

import com.example.onestepcredit.application.port.out.NotificationSenderPort;
import com.example.onestepcredit.domain.exception.NotificationDeliveryException;
import com.example.onestepcredit.domain.model.Credit;
import com.example.onestepcredit.infrastructure.config.NotificationProperties;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(prefix = "onestep.notifications", name = "enabled", havingValue = "true")
public class SmtpNotificationSenderAdapter implements NotificationSenderPort {
    private static final Logger log = LoggerFactory.getLogger(SmtpNotificationSenderAdapter.class);

    private final JavaMailSender mailSender;
    private final CreditEmailComposer composer;
    private final NotificationProperties properties;

    public SmtpNotificationSenderAdapter(
            JavaMailSender mailSender,
            CreditEmailComposer composer,
            NotificationProperties properties
    ) {
        this.mailSender = mailSender;
        this.composer = composer;
        this.properties = properties;
        log.info("Notificaciones por SMTP ACTIVAS. Remitente: {}", properties.from());
    }

    @Override
    public void send(Credit credit, String recipient) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, true, StandardCharsets.UTF_8.name());

            helper.setFrom(properties.from());
            helper.setTo(recipient);
            helper.setSubject(composer.subject(credit));

            helper.setText(composer.textBody(credit), composer.htmlBody(credit));

            mailSender.send(message);

        } catch (MailException | jakarta.mail.MessagingException exception) {
            throw new NotificationDeliveryException(
                    "No se pudo enviar el correo a " + recipient + ": " + exception.getMessage(),
                    exception);
        }
    }
}
