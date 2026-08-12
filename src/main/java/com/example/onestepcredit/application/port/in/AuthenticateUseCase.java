package com.example.onestepcredit.application.port.in;

import com.example.onestepcredit.domain.model.User;

import java.time.Instant;

public interface AuthenticateUseCase {
    AuthSession authenticate(String email, String rawPassword);

    record AuthSession(String token, Instant expiresAt, User user) {
    }
}
