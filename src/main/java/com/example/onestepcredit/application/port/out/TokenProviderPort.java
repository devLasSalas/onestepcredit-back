package com.example.onestepcredit.application.port.out;

import com.example.onestepcredit.domain.model.User;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TokenProviderPort {
    IssuedToken issue(User user);

    Optional<UUID> resolveUserId(String token);

    record IssuedToken(String value, Instant expiresAt) {
    }
}
