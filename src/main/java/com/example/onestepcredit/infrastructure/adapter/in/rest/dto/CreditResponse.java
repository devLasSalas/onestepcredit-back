package com.example.onestepcredit.infrastructure.adapter.in.rest.dto;

import com.example.onestepcredit.domain.model.Credit;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Credito registrado")
public record CreditResponse(
        UUID id,
        String clientName,
        String clientDocument,
        BigDecimal amount,
        BigDecimal interestRate,
        Integer termMonths,
        String commercialName,
        String status,
        String notificationStatus,
        Instant createdAt,
        BigDecimal monthlyPayment,
        BigDecimal totalPayment,
        BigDecimal totalInterest
) {
    public static CreditResponse from(Credit credit) {
        return new CreditResponse(
                credit.id(),
                credit.clientName(),
                credit.clientDocument(),
                credit.amount(),
                credit.interestRate(),
                credit.termMonths(),
                credit.commercialName(),
                credit.status().name(),
                credit.notificationStatus().name(),
                credit.createdAt(),
                credit.monthlyPayment(),
                credit.totalPayment(),
                credit.totalInterest()
        );
    }
}
