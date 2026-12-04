package com.servicestore.notification.delivery;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * One row per consumed event: the deduplication record ("have I already sent this?") and a
 * delivery log for troubleshooting. The verification code itself is never stored.
 * Rows are created with an INSERT ... ON CONFLICT DO NOTHING (see the repository), never via save().
 */
@Entity
@Table(name = "email_delivery")
public class EmailDelivery {

    private static final int MAX_ERROR_LENGTH = 500;

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "event_type", nullable = false, updatable = false, length = 100)
    private String eventType;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false, length = 254)
    private String recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DeliveryStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "last_error", length = MAX_ERROR_LENGTH)
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Version
    private Long version;

    protected EmailDelivery() {
    }

    public void startAttempt(Instant now) {
        attempts++;
        status = DeliveryStatus.PENDING;
        updatedAt = now;
    }

    public void markSent(Instant now) {
        status = DeliveryStatus.SENT;
        sentAt = now;
        lastError = null;
        updatedAt = now;
    }

    public void markExpired(Instant now) {
        status = DeliveryStatus.EXPIRED;
        updatedAt = now;
    }

    public void markRetrying(String error, Instant now) {
        status = DeliveryStatus.RETRYING;
        lastError = truncate(error);
        updatedAt = now;
    }

    public void markFailed(String error, Instant now) {
        status = DeliveryStatus.FAILED;
        lastError = truncate(error);
        updatedAt = now;
    }

    private static String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= MAX_ERROR_LENGTH ? text : text.substring(0, MAX_ERROR_LENGTH);
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public UUID getUserId() { return userId; }
    public String getRecipient() { return recipient; }
    public DeliveryStatus getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getSentAt() { return sentAt; }
}
