package com.example.onestepcredit.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "onestep.security.jwt")
public record JwtProperties(
        String secret,
        String issuer,
        Duration expiration
) {
    public JwtProperties {
        issuer = (issuer == null || issuer.isBlank()) ? "onestep-credit" : issuer;
        expiration = expiration == null ? Duration.ofHours(8) : expiration;
    }
}
