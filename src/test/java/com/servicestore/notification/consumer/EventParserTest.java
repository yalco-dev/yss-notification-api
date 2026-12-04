package com.servicestore.notification.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class EventParserTest {

    private final EventParser parser = new EventParser(JsonMapper.builder().build(),
            Validation.buildDefaultValidatorFactory().getValidator());

    /** Exactly the shape auth-service's outbox publishes. */
    private static final String VALID = """
            {"eventId":"6f1c2a9e-3b1d-4c55-9a8e-1f2b3c4d5e6f",
             "occurredAt":"2026-12-04T13:00:00Z",
             "userId":"a3b2c1d0-1111-2222-3333-444455556666",
             "email":"ivan@example.com",
             "username":"ivan.petrov",
             "code":"048391",
             "expiresAt":"2026-12-04T13:15:00Z"}
            """;

    @Test
    void parsesTheAuthServiceEvent() {
        EmailVerificationRequestedEvent event = parser.parseEmailVerificationRequested(VALID);
        assertThat(event.code()).isEqualTo("048391");
        assertThat(event.expiresAt()).hasToString("2026-12-04T13:15:00Z");
    }

    @Test
    void ignoresFieldsAddedLaterByTheProducer() {
        String withExtra = VALID.replace("\"code\"", "\"locale\":\"bg\",\"code\"");
        assertThat(parser.parseEmailVerificationRequested(withExtra).username()).isEqualTo("ivan.petrov");
    }

    @Test
    void rejectsMalformedJsonWithoutLeakingThePayload() {
        assertThatThrownBy(() -> parser.parseEmailVerificationRequested("{\"code\":\"123456\""))
                .isInstanceOf(InvalidEventException.class)
                .message().doesNotContain("123456");
    }

    @Test
    void rejectsMissingOrInvalidFields() {
        String badCode = VALID.replace("\"048391\"", "\"12ab\"");
        assertThatThrownBy(() -> parser.parseEmailVerificationRequested(badCode))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("code");
    }

    @Test
    void toStringNeverShowsTheCodeOrEmail() {
        String text = parser.parseEmailVerificationRequested(VALID).toString();
        assertThat(text).doesNotContain("048391").doesNotContain("ivan@example.com");
    }
}
