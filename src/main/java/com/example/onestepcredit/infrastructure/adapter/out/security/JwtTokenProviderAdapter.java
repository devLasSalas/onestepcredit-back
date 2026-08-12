package com.example.onestepcredit.infrastructure.adapter.out.security;

import com.example.onestepcredit.application.port.out.TokenProviderPort;
import com.example.onestepcredit.domain.model.User;
import com.example.onestepcredit.infrastructure.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Component
public class JwtTokenProviderAdapter implements TokenProviderPort {
    private static final Logger log = LoggerFactory.getLogger(JwtTokenProviderAdapter.class);

    private static final int MIN_SECRET_LENGTH = 32;

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtTokenProviderAdapter(JwtProperties properties) {
        if (properties.secret() == null
                || properties.secret().getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "onestep.security.jwt.secret debe tener al menos " + MIN_SECRET_LENGTH
                            + " caracteres. Configura la variable de entorno JWT_SECRET.");
        }

        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(
                properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public IssuedToken issue(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.expiration());

        String token = Jwts.builder()
                .subject(user.id().toString())
                .issuer(properties.issuer())
                .claim("email", user.email())
                .claim("role", user.role().name())
                .claim("name", user.fullName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();

        return new IssuedToken(token, expiresAt);
    }

    @Override
    public Optional<UUID> resolveUserId(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(properties.issuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return Optional.of(UUID.fromString(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException exception) {
            log.debug("Token rechazado: {}", exception.getMessage());
            return Optional.empty();
        }
    }
}
