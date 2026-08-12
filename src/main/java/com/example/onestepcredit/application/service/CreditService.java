package com.example.onestepcredit.application.service;

import com.example.onestepcredit.application.port.in.GetCreditSummaryUseCase;
import com.example.onestepcredit.application.port.in.GetCreditUseCase;
import com.example.onestepcredit.application.port.in.ListCreditsUseCase;
import com.example.onestepcredit.application.port.in.RegisterCreditCommand;
import com.example.onestepcredit.application.port.in.RegisterCreditUseCase;
import com.example.onestepcredit.application.port.out.CreditNotificationPort;
import com.example.onestepcredit.application.port.out.CreditRepositoryPort;
import com.example.onestepcredit.domain.exception.CreditNotFoundException;
import com.example.onestepcredit.domain.exception.DuplicateCreditException;
import com.example.onestepcredit.domain.model.Credit;
import com.example.onestepcredit.domain.model.CreditNotification;
import com.example.onestepcredit.domain.model.CreditQuery;
import com.example.onestepcredit.domain.model.CreditSummary;
import com.example.onestepcredit.domain.model.PageResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class CreditService implements
        RegisterCreditUseCase,
        ListCreditsUseCase,
        GetCreditUseCase,
        GetCreditSummaryUseCase {
    private static final Logger log = LoggerFactory.getLogger(CreditService.class);

    private static final Duration DUPLICATE_WINDOW = Duration.ofSeconds(60);

    private final CreditRepositoryPort creditRepository;
    private final CreditNotificationPort notificationPort;
    private final Clock clock;
    private final String notificationRecipient;

    public CreditService(
            CreditRepositoryPort creditRepository,
            CreditNotificationPort notificationPort,
            Clock clock,
            @Value("${onestep.notifications.recipient}") String notificationRecipient
    ) {
        this.creditRepository = creditRepository;
        this.notificationPort = notificationPort;
        this.clock = clock;
        this.notificationRecipient = notificationRecipient;
    }

    @Override
    @Transactional
    public Credit register(RegisterCreditCommand command) {
        Instant now = clock.instant();

        Credit credit = Credit.register(
                command.clientName(),
                command.clientDocument(),
                command.amount(),
                command.interestRate(),
                command.termMonths(),
                command.commercialName(),
                now
        );

        boolean duplicated = creditRepository.existsRecentDuplicate(
                credit.clientDocument(),
                credit.amount(),
                now.minus(DUPLICATE_WINDOW)
        );
        if (duplicated) {
            throw new DuplicateCreditException(credit.clientDocument());
        }

        Credit saved = creditRepository.save(credit);
        notificationPort.enqueue(
                CreditNotification.queue(saved.id(), notificationRecipient, now)
        );

        log.info("Credito {} registrado por {}; notificacion encolada para {}",
                saved.id(), saved.commercialName(), notificationRecipient);

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Credit> list(CreditQuery query) {
        return creditRepository.search(query);
    }

    @Override
    @Transactional(readOnly = true)
    public Credit getById(UUID id) {
        return creditRepository.findById(id)
                .orElseThrow(() -> new CreditNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CreditSummary summary() {
        return creditRepository.summary();
    }
}
