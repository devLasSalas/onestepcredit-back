package com.example.onestepcredit.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "onestep.notifications")
public record NotificationProperties(
        String recipient,
        String from,
        boolean enabled,
        int batchSize,
        long pollIntervalMs,
        long initialDelayMs
) {
    public NotificationProperties {
        recipient = (recipient == null || recipient.isBlank())
                ? "fyasocialcapital@gmail.com"
                : recipient.strip();
        from = (from == null || from.isBlank()) ? recipient : from.strip();
        batchSize = batchSize <= 0 ? 20 : batchSize;
        pollIntervalMs = pollIntervalMs <= 0 ? 15_000L : pollIntervalMs;
        initialDelayMs = initialDelayMs < 0 ? 10_000L : initialDelayMs;
    }
}
