package com.example.onestepcredit.infrastructure.adapter.in.rest.dto;

import com.example.onestepcredit.domain.model.CreditSummary;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Metricas agregadas de la cartera")
public record CreditSummaryResponse(
        long count,
        BigDecimal totalAmount,
        BigDecimal averageAmount,
        BigDecimal averageTerm
) {
    public static CreditSummaryResponse from(CreditSummary summary) {
        return new CreditSummaryResponse(
                summary.count(),
                summary.totalAmount(),
                summary.averageAmount(),
                summary.averageTerm()
        );
    }
}
