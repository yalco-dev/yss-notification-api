package com.servicestore.notification.events;

/**
 * Topics this service consumes. They are owned by the producing service (auth-service);
 * keep these names in sync with its contract.
 */
public final class Topics {

    public static final String EMAIL_VERIFICATION_REQUESTED = "auth.email-verification-requested.v1";

    /** Spring Kafka's DeadLetterPublishingRecoverer appends this to the source topic name. */
    public static final String DEAD_LETTER_SUFFIX = "-dlt";

    /** Header written by auth-service's outbox publisher. */
    public static final String EVENT_TYPE_HEADER = "eventType";

    private Topics() {
    }
}
