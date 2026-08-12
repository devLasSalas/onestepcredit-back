package com.example.onestepcredit.infrastructure.adapter.in.rest.dto;

import com.example.onestepcredit.application.port.in.AuthenticateUseCase;
import com.example.onestepcredit.domain.model.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Sesion emitida tras un login correcto")
public record LoginResponse(
        String token,
        Instant expiresAt,
        UserResponse user
) {
    public static LoginResponse from(AuthenticateUseCase.AuthSession session) {
        return new LoginResponse(
                session.token(),
                session.expiresAt(),
                UserResponse.from(session.user())
        );
    }

    @Schema(description = "Usuario autenticado")
    public record UserResponse(UUID id, String fullName, String email, String role) {
        public static UserResponse from(User user) {
            return new UserResponse(
                    user.id(),
                    user.fullName(),
                    user.email(),
                    user.role().name()
            );
        }
    }
}
