package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;

public record CreditSummaryProjection(
        Long count,
        BigDecimal totalAmount,
        Double averageAmount,
        Double averageTerm
) {
}
