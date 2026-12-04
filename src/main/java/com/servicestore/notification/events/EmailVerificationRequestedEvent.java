package com.servicestore.notification.events;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * This service's own copy of auth-service's event contract. It is deliberately a separate class
 * (not a shared library), so the two services only share the JSON format.
 * ignoreUnknown: the producer may add new fields without breaking this consumer.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EmailVerificationRequestedEvent(
        @NotNull UUID eventId,
        @NotNull Instant occurredAt,
        @NotNull UUID userId,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 30) String username,
        @NotNull @Pattern(regexp = "^\\d{6}$") String code,
        @NotNull Instant expiresAt) {

    public static final String TYPE = "EmailVerificationRequested";

    /** The code and the address must never end up in logs. */
    @Override
    public String toString() {
        return "EmailVerificationRequestedEvent[eventId=" + eventId + ", userId=" + userId
                + ", email=***, code=***, expiresAt=" + expiresAt + "]";
    }
}
