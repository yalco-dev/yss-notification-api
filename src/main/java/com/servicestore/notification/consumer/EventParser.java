package com.servicestore.notification.consumer;

import java.util.Set;
import java.util.stream.Collectors;

import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Turns the raw JSON payload into a validated event, or explains exactly why it can't. */
@Component
public class EventParser {

    private final JsonMapper jsonMapper;
    private final Validator validator;

    public EventParser(JsonMapper jsonMapper, Validator validator) {
        this.jsonMapper = jsonMapper;
        this.validator = validator;
    }

    public EmailVerificationRequestedEvent parseEmailVerificationRequested(String json) {
        if (json == null || json.isBlank()) {
            throw new InvalidEventException("Message has no payload.");
        }
        EmailVerificationRequestedEvent event;
        try {
            event = jsonMapper.readValue(json, EmailVerificationRequestedEvent.class);
        } catch (JacksonException e) {
            // Don't attach the raw payload: it contains the verification code.
            throw new InvalidEventException("Payload is not a valid " + EmailVerificationRequestedEvent.TYPE
                    + " event: " + e.getOriginalMessage());
        }
        Set<ConstraintViolation<EmailVerificationRequestedEvent>> violations = validator.validate(event);
        if (!violations.isEmpty()) {
            String fields = violations.stream()
                    .map(v -> v.getPropertyPath().toString())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new InvalidEventException("Event " + event.eventId() + " has invalid fields: " + fields);
        }
        return event;
    }
}
