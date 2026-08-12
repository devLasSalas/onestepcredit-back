package com.example.onestepcredit.domain.model;

import com.example.onestepcredit.domain.exception.InvalidCreditException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Credit(
        UUID id,
        String clientName,
        String clientDocument,
        BigDecimal amount,
        BigDecimal interestRate,
        int termMonths,
        String commercialName,
        CreditStatus status,
        NotificationStatus notificationStatus,
        Instant createdAt
) {
    public static final BigDecimal MIN_AMOUNT = new BigDecimal("100000");
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("500000000");
    public static final BigDecimal MIN_RATE = new BigDecimal("0.1");
    public static final BigDecimal MAX_RATE = new BigDecimal("100");
    public static final int MIN_TERM_MONTHS = 1;
    public static final int MAX_TERM_MONTHS = 120;
    public static final int MIN_NAME_LENGTH = 3;
    public static final int MAX_NAME_LENGTH = 80;

    public Credit {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(notificationStatus, "notificationStatus");
        Objects.requireNonNull(createdAt, "createdAt");

        clientName = requireName(clientName, "clientName", "el nombre del cliente");
        commercialName = requireName(commercialName, "commercialName", "el nombre del comercial");
        clientDocument = requireDocument(clientDocument);
        amount = requireAmount(amount);
        interestRate = requireRate(interestRate);
        requireTerm(termMonths);
    }

    public static Credit register(
            String clientName,
            String clientDocument,
            BigDecimal amount,
            BigDecimal interestRate,
            int termMonths,
            String commercialName,
            Instant createdAt
    ) {
        return new Credit(
                UUID.randomUUID(),
                clientName,
                clientDocument,
                amount,
                interestRate,
                termMonths,
                commercialName,
                CreditStatus.PENDING,
                NotificationStatus.QUEUED,
                createdAt
        );
    }

    public Credit withNotificationStatus(NotificationStatus next) {
        return new Credit(id, clientName, clientDocument, amount, interestRate, termMonths,
                commercialName, status, next, createdAt);
    }

    public BigDecimal monthlyPayment() {
        BigDecimal rate = interestRate.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);

        if (rate.signum() == 0) {
            return amount.divide(BigDecimal.valueOf(termMonths), 2, RoundingMode.HALF_UP);
        }

        double factor = 1 - Math.pow(1 + rate.doubleValue(), -termMonths);
        return amount.multiply(rate)
                .divide(BigDecimal.valueOf(factor), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal totalPayment() {
        return monthlyPayment().multiply(BigDecimal.valueOf(termMonths))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal totalInterest() {
        return totalPayment().subtract(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private static String requireName(String value, String field, String label) {
        if (value == null || value.isBlank()) {
            throw new InvalidCreditException(field, "Debe indicarse " + label + ".");
        }
        String normalized = value.strip().replaceAll("\\s{2,}", " ");
        if (normalized.length() < MIN_NAME_LENGTH || normalized.length() > MAX_NAME_LENGTH) {
            throw new InvalidCreditException(field,
                    "El nombre debe tener entre " + MIN_NAME_LENGTH + " y " + MAX_NAME_LENGTH
                            + " caracteres.");
        }
        return normalized;
    }

    private static String requireDocument(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidCreditException("clientDocument", "Debe indicarse la cedula o ID.");
        }
        String digits = value.strip();
        if (!digits.matches("\\d{6,15}")) {
            throw new InvalidCreditException("clientDocument",
                    "La cedula debe contener entre 6 y 15 digitos, sin puntos ni espacios.");
        }
        return digits;
    }

    private static BigDecimal requireAmount(BigDecimal value) {
        if (value == null) {
            throw new InvalidCreditException("amount", "Debe indicarse el valor del credito.");
        }
        BigDecimal scaled = value.setScale(2, RoundingMode.HALF_UP);
        if (scaled.compareTo(MIN_AMOUNT) < 0 || scaled.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidCreditException("amount",
                    "El valor del credito debe estar entre " + MIN_AMOUNT + " y " + MAX_AMOUNT + ".");
        }
        return scaled;
    }

    private static BigDecimal requireRate(BigDecimal value) {
        if (value == null) {
            throw new InvalidCreditException("interestRate", "Debe indicarse la tasa de interes.");
        }
        BigDecimal scaled = value.setScale(2, RoundingMode.HALF_UP);
        if (scaled.compareTo(MIN_RATE) < 0 || scaled.compareTo(MAX_RATE) > 0) {
            throw new InvalidCreditException("interestRate",
                    "La tasa mensual debe estar entre " + MIN_RATE + " % y " + MAX_RATE + " %.");
        }
        return scaled;
    }

    private static void requireTerm(int value) {
        if (value < MIN_TERM_MONTHS || value > MAX_TERM_MONTHS) {
            throw new InvalidCreditException("termMonths",
                    "El plazo debe estar entre " + MIN_TERM_MONTHS + " y " + MAX_TERM_MONTHS
                            + " meses.");
        }
    }
}
