package com.servicestore.notification.config;

import com.servicestore.notification.consumer.InvalidEventException;
import com.servicestore.notification.delivery.DeliveryTracker;
import com.servicestore.notification.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailPreparationException;
import org.thymeleaf.exceptions.TemplateEngineException;

/**
 * Error handling for every @KafkaListener. Spring Boot plugs a CommonErrorHandler bean
 * into its auto-configured listener container factory automatically.
 *
 *  - Temporary problems (mail server down, database hiccup): retried with exponential backoff.
 *  - Permanent problems (malformed event, bad template, invalid address): no retries.
 *  - When retries are exhausted or the problem is permanent, the record goes to "<topic>-dlt"
 *    so it never blocks the messages behind it, and can be inspected and replayed later.
 */
@Configuration
public class KafkaConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafkaTemplate,
                                                 DeliveryTracker tracker,
                                                 RetrySettings retry) {
        DeadLetterPublishingRecoverer deadLetter = new DeadLetterPublishingRecoverer(kafkaTemplate);
        ConsumerRecordRecoverer recoverer = (record, exception) -> {
            tracker.markGivenUp(record, exception);
            deadLetter.accept(record, exception);
        };

        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(retry.maxRetries());
        backOff.setInitialInterval(retry.initialInterval().toMillis());
        backOff.setMultiplier(retry.multiplier());
        backOff.setMaxInterval(retry.maxInterval().toMillis());

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(
                InvalidEventException.class,
                MailParseException.class,
                MailPreparationException.class,
                TemplateEngineException.class);
        return handler;
    }

    /**
     * The dead-letter topic. The recoverer writes to the SAME partition number as the original
     * record, so this topic needs at least as many partitions as the source topic (3).
     */
    @Bean
    public NewTopic emailVerificationDeadLetterTopic(@Value("${app.kafka.topic-replicas:1}") int replicas) {
        return TopicBuilder.name(Topics.EMAIL_VERIFICATION_REQUESTED + Topics.DEAD_LETTER_SUFFIX)
                .partitions(3)
                .replicas(replicas)
                .build();
    }
}
