package com.servicestore.notification.delivery;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.servicestore.notification.consumer.EventParser;
import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps the delivery log. Each method is its own SHORT transaction on purpose: the slow SMTP
 * call happens between them, and we never want a database transaction (and connection) held
 * open while waiting for a mail server.
 */
@Service
public class DeliveryTracker {

    private static final Logger log = LoggerFactory.getLogger(DeliveryTracker.class);

    private final EmailDeliveryRepository repository;
    private final EventParser parser;
    private final Clock clock;

    public DeliveryTracker(EmailDeliveryRepository repository, EventParser parser, Clock clock) {
        this.repository = repository;
        this.parser = parser;
        this.clock = clock;
    }

    /** Deduplicates by eventId, skips expired codes, and otherwise registers a new attempt. */
    @Transactional
    public DeliveryDecision begin(EmailVerificationRequestedEvent event, Instant now) {
        repository.insertIfAbsent(UUID.randomUUID(), event.eventId(), EmailVerificationRequestedEvent.TYPE,
                event.userId(), event.email(), now);
        EmailDelivery delivery = repository.findByEventId(event.eventId())
                .orElseThrow(() -> new IllegalStateException("Delivery row missing right after insert"));

        if (delivery.getStatus().isFinal()) {
            return new DeliveryDecision.Skip("already " + delivery.getStatus() + " (duplicate delivery of event)");
        }
        if (!now.isBefore(event.expiresAt())) {
            delivery.markExpired(now);
            return new DeliveryDecision.Skip("code expired at " + event.expiresAt() + " before it could be sent");
        }
        delivery.startAttempt(now);
        return new DeliveryDecision.Send(delivery.getId(), delivery.getAttempts());
    }

    @Transactional
    public void markSent(UUID deliveryId) {
        repository.findById(deliveryId).ifPresent(d -> d.markSent(clock.instant()));
    }

    @Transactional
    public void markRetrying(UUID deliveryId, Exception error) {
        repository.findById(deliveryId).ifPresent(d -> d.markRetrying(describe(error), clock.instant()));
    }

    /**
     * Called by the Kafka error handler when it gives up on a record, right before it goes to the DLT.
     * Must never throw: failing here would stop the record from reaching the dead-letter topic.
     */
    @Transactional
    public void markGivenUp(ConsumerRecord<?, ?> record, Exception error) {
        try {
            if (record.value() instanceof String json) {
                UUID eventId = parser.parseEmailVerificationRequested(json).eventId();
                repository.findByEventId(eventId).ifPresent(d -> d.markFailed(describe(error), clock.instant()));
            }
        } catch (RuntimeException e) {
            // Unparseable events have no delivery row; nothing to update.
            log.debug("No delivery row to mark as failed for {}-{}@{}", record.topic(), record.partition(), record.offset());
        }
    }

    private static String describe(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getClass().getSimpleName() + ": " + root.getMessage();
    }
}
