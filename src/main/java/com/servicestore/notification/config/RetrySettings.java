package com.servicestore.notification.config;

import java.time.Duration;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Retries for a failing message before it goes to the dead-letter topic.
 * Retries are blocking: the partition waits, which keeps each user's events in order.
 * Keep the total retry time well below the consumer's max.poll.interval.ms (5 minutes by default).
 */
@Validated
@ConfigurationProperties(prefix = "app.kafka.retry")
public record RetrySettings(
        @Min(0) int maxRetries,
        @NotNull Duration initialInterval,
        double multiplier,
        @NotNull Duration maxInterval) {
}
