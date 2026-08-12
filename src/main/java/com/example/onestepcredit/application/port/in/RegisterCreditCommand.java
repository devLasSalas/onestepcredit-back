package com.example.onestepcredit.application.port.in;

import java.math.BigDecimal;

public record RegisterCreditCommand(
        String clientName,
        String clientDocument,
        BigDecimal amount,
        BigDecimal interestRate,
        int termMonths,
        String commercialName
) {
}
