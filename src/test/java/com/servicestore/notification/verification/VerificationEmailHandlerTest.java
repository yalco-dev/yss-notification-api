package com.servicestore.notification.verification;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import com.servicestore.notification.delivery.DeliveryDecision;
import com.servicestore.notification.delivery.DeliveryTracker;
import com.servicestore.notification.email.EmailRenderer;
import com.servicestore.notification.email.EmailSender;
import com.servicestore.notification.email.RenderedEmail;
import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

class VerificationEmailHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-04T13:00:00Z");

    private final DeliveryTracker tracker = mock(DeliveryTracker.class);
    private final EmailRenderer renderer = mock(EmailRenderer.class);
    private final EmailSender sender = mock(EmailSender.class);
    private final VerificationEmailHandler handler = new VerificationEmailHandler(
            tracker, renderer, sender, Clock.fixed(NOW, ZoneOffset.UTC));

    private final EmailVerificationRequestedEvent event = new EmailVerificationRequestedEvent(
            UUID.randomUUID(), NOW, UUID.randomUUID(), "ivan@example.com", "ivan", "048391", NOW.plusSeconds(900));
    private final RenderedEmail email = new RenderedEmail("subject", "<p>048391</p>", "048391");
    private final UUID deliveryId = UUID.randomUUID();

    @Test
    void sendsAndRecordsSuccess() {
        when(tracker.begin(event, NOW)).thenReturn(new DeliveryDecision.Send(deliveryId, 1));
        when(renderer.verificationCode(event, NOW)).thenReturn(email);

        handler.handle(event);

        verify(sender).send("ivan@example.com", email);
        verify(tracker).markSent(deliveryId);
    }

    @Test
    void doesNotSendWhenTrackerSaysSkip() {
        when(tracker.begin(event, NOW)).thenReturn(new DeliveryDecision.Skip("already SENT"));

        handler.handle(event);

        verify(sender, never()).send(any(), any());
        verify(tracker, never()).markSent(any());
    }

    @Test
    void recordsFailureAndRethrowsSoKafkaRetries() {
        when(tracker.begin(event, NOW)).thenReturn(new DeliveryDecision.Send(deliveryId, 1));
        when(renderer.verificationCode(event, NOW)).thenReturn(email);
        MailSendException failure = new MailSendException("Connection refused");
        doThrow(failure).when(sender).send("ivan@example.com", email);

        assertThatThrownBy(() -> handler.handle(event)).isSameAs(failure);

        verify(tracker).markRetrying(eq(deliveryId), eq(failure));
        verify(tracker, never()).markSent(any());
    }
}
