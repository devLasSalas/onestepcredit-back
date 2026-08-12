package com.example.onestepcredit.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "onestep.security.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        Duration window,
        int generalCapacity,
        int loginCapacity,
        boolean trustForwardedFor
) {
    public RateLimitProperties {
        window = window == null ? Duration.ofMinutes(1) : window;
        generalCapacity = generalCapacity <= 0 ? 100 : generalCapacity;
        loginCapacity = loginCapacity <= 0 ? 5 : loginCapacity;
    }
}
