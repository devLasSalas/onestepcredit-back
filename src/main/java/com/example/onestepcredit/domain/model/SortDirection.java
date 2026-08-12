package com.example.onestepcredit.domain.model;

import java.util.Locale;

public enum SortDirection {
    ASC,
    DESC;

    public static SortDirection from(String raw) {
        if (raw != null && "asc".equalsIgnoreCase(raw.strip())) {
            return ASC;
        }
        return DESC;
    }

    public boolean isAscending() {
        return this == ASC;
    }

    public String lowercase() {
        return name().toLowerCase(Locale.ROOT);
    }
}
