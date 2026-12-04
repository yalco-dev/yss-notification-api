package com.servicestore.notification.verification;

import java.time.Clock;

import com.servicestore.notification.delivery.DeliveryDecision;
import com.servicestore.notification.delivery.DeliveryTracker;
import com.servicestore.notification.email.EmailRenderer;
import com.servicestore.notification.email.EmailSender;
import com.servicestore.notification.email.RenderedEmail;
import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;

/**
 * Sends the verification-code email for one event:
 *   1. deduplicate and check expiry (short DB transaction)
 *   2. render and send (no transaction open while talking to the mail server)
 *   3. record the outcome (short DB transaction)
 *
 * Delivery is effectively-once, not exactly-once: if the process dies after the mail server
 * accepted the email but before step 3, Kafka redelivers and the user gets the same code twice.
 * That's harmless (same code), and it's the price of never losing an email.
 */
@Service
public class VerificationEmailHandler {

    private static final Logger log = LoggerFactory.getLogger(VerificationEmailHandler.class);

    private final DeliveryTracker tracker;
    private final EmailRenderer renderer;
    private final EmailSender sender;
    private final Clock clock;

    public VerificationEmailHandler(DeliveryTracker tracker, EmailRenderer renderer, EmailSender sender, Clock clock) {
        this.tracker = tracker;
        this.renderer = renderer;
        this.sender = sender;
        this.clock = clock;
    }

    public void handle(EmailVerificationRequestedEvent event) {
        DeliveryDecision decision = tracker.begin(event, clock.instant());

        if (decision instanceof DeliveryDecision.Skip skip) {
            log.info("Verification email for user {} not sent (event {}): {}", event.userId(), event.eventId(), skip.reason());
            return;
        }

        DeliveryDecision.Send send = (DeliveryDecision.Send) decision;
        RenderedEmail email = renderer.verificationCode(event, clock.instant());
        try {
            sender.send(event.email(), email);
        } catch (MailException e) {
            tracker.markRetrying(send.deliveryId(), e);
            log.warn("Sending verification email for user {} failed on attempt {} (event {}): {}",
                    event.userId(), send.attempt(), event.eventId(), e.getMessage());
            throw e; // the Kafka error handler decides: retry with backoff, or dead-letter topic
        }
        tracker.markSent(send.deliveryId());
        log.info("Verification email sent to user {} (event {}, attempt {})", event.userId(), event.eventId(), send.attempt());
    }
}
