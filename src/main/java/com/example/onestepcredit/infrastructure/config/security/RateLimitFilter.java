package com.example.onestepcredit.infrastructure.config.security;

import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.ApiErrorResponse;
import com.example.onestepcredit.infrastructure.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(1)
public class RateLimitFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(RateLimitProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        if (!properties.enabled()) {
            return true;
        }
        String path = request.getRequestURI();

        return path.contains("/swagger-ui")
                || path.contains("/v3/api-docs")
                || path.contains("/actuator");
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        boolean isLogin = request.getRequestURI().endsWith("/auth/login");
        int capacity = isLogin ? properties.loginCapacity() : properties.generalCapacity();
        String key = (isLogin ? "login:" : "api:") + resolveClient(request);

        Counter counter = counters.compute(key, (ignored, current) ->
                current == null || current.isExpired() ? new Counter(properties.window()) : current);

        int used = counter.increment();

        response.setHeader("X-RateLimit-Limit", String.valueOf(capacity));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, capacity - used)));

        if (used > capacity) {
            rejectWithTooManyRequests(request, response, counter);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void rejectWithTooManyRequests(
            HttpServletRequest request, HttpServletResponse response, Counter counter)
            throws IOException {
        long retryAfterSeconds = Math.max(1, counter.secondsUntilReset());
        log.warn("Limite de peticiones excedido en {} desde {}",
                request.getRequestURI(), resolveClient(request));

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));

        ApiErrorResponse body = ApiErrorResponse.of(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                "RATE_LIMITED",
                "Demasiadas solicitudes. Intenta de nuevo en " + retryAfterSeconds + " segundos.",
                request.getRequestURI()
        );
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }

    private String resolveClient(HttpServletRequest request) {
        if (properties.trustForwardedFor()) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }

    @Scheduled(fixedDelay = 300_000)
    void evictExpiredCounters() {
        counters.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }

    private static final class Counter {
        private final Instant resetAt;
        private final AtomicInteger hits = new AtomicInteger();

        private Counter(java.time.Duration window) {
            this.resetAt = Instant.now().plus(window);
        }

        int increment() {
            return hits.incrementAndGet();
        }

        boolean isExpired() {
            return Instant.now().isAfter(resetAt);
        }

        long secondsUntilReset() {
            return java.time.Duration.between(Instant.now(), resetAt).toSeconds();
        }
    }
}
