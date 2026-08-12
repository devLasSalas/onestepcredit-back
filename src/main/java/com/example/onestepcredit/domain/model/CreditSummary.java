package com.example.onestepcredit.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record CreditSummary(
        long count,
        BigDecimal totalAmount,
        BigDecimal averageAmount,
        BigDecimal averageTerm
) {
    public CreditSummary {
        totalAmount = scale(totalAmount);
        averageAmount = scale(averageAmount);
        averageTerm = scale(averageTerm);
    }

    public static CreditSummary empty() {
        return new CreditSummary(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : value.setScale(2, RoundingMode.HALF_UP);
    }
}
