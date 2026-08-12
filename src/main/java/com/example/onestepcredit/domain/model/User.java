package com.example.onestepcredit.domain.model;

import java.time.Instant;
import java.util.UUID;

public record User(
        UUID id,
        String fullName,
        String email,
        String passwordHash,
        UserRole role,
        boolean enabled,
        Instant createdAt
) {
    public boolean isDisabled() {
        return !enabled;
    }
}
