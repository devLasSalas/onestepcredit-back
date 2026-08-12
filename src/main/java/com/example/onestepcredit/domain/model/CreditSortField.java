package com.example.onestepcredit.domain.model;

import java.util.Locale;

public enum CreditSortField {
    CREATED_AT("createdAt"),
    AMOUNT("amount");

    private final String property;

    CreditSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static CreditSortField from(String raw) {
        if (raw == null || raw.isBlank()) {
            return CREATED_AT;
        }
        String normalized = raw.strip().toUpperCase(Locale.ROOT).replace("_", "");
        for (CreditSortField field : values()) {
            if (field.name().replace("_", "").equals(normalized)) {
                return field;
            }
        }
        return CREATED_AT;
    }
}
