package com.servicestore.notification.consumer;

import java.nio.charset.StandardCharsets;

import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import com.servicestore.notification.events.Topics;
import com.servicestore.notification.verification.VerificationEmailHandler;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Entry point for auth-service's verification-code events. Deliberately thin: parse, then delegate.
 * Any exception thrown here is handled by the DefaultErrorHandler in KafkaConfig (retry, then DLT).
 * The offset is committed only after this method returns normally (ack-mode: record).
 */
@Component
public class EmailVerificationListener {

    private static final Logger log = LoggerFactory.getLogger(EmailVerificationListener.class);

    private final EventParser parser;
    private final VerificationEmailHandler handler;

    public EmailVerificationListener(EventParser parser, VerificationEmailHandler handler) {
        this.parser = parser;
        this.handler = handler;
    }

    @KafkaListener(id = "email-verification-requested", topics = Topics.EMAIL_VERIFICATION_REQUESTED)
    public void onMessage(ConsumerRecord<String, String> record) {
        String eventType = header(record, Topics.EVENT_TYPE_HEADER);
        if (eventType != null && !EmailVerificationRequestedEvent.TYPE.equals(eventType)) {
            // Tolerate other event types on this topic instead of failing on them.
            log.debug("Ignoring event type {} at {}-{}@{}", eventType, record.topic(), record.partition(), record.offset());
            return;
        }
        handler.handle(parser.parseEmailVerificationRequested(record.value()));
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null || header.value() == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
