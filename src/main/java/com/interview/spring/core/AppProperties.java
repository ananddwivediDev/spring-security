package com.interview.spring.core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * TOPIC: type-safe configuration with {@code @ConfigurationProperties}.
 *
 * <p>Binds every property under {@code app.*} in application.yml (relaxed binding: {@code audit-banner},
 * {@code auditBanner}, {@code AUDIT_BANNER} env var all map to {@code auditBanner}).
 * {@code @Validated} makes the application FAIL AT STARTUP if a value is invalid (fail fast).
 * Registered by {@code @ConfigurationPropertiesScan} on the main class.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank String name,
        String version,
        String environmentMessage,
        @Valid @NotNull Jwt jwt,
        @Valid Features features) {

    public record Jwt(
            @NotBlank @Size(min = 32, message = "JWT secret must be at least 32 characters for HS256") String secret,
            @NotNull Duration expiry,
            @NotBlank String issuer) {
    }

    public record Features(boolean auditBanner) {
    }
}
