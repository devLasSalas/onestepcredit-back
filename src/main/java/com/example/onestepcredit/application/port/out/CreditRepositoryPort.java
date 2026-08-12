package com.example.onestepcredit.application.port.out;

import com.example.onestepcredit.domain.model.Credit;
import com.example.onestepcredit.domain.model.CreditQuery;
import com.example.onestepcredit.domain.model.CreditSummary;
import com.example.onestepcredit.domain.model.PageResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface CreditRepositoryPort {
    Credit save(Credit credit);

    Optional<Credit> findById(UUID id);

    PageResult<Credit> search(CreditQuery query);

    CreditSummary summary();

    boolean existsRecentDuplicate(String clientDocument, BigDecimal amount, Instant since);
}
