package com.servicestore.notification.delivery;

public enum DeliveryStatus {
    /** Received, about to be sent. */
    PENDING,
    /** A send attempt failed; the Kafka error handler will retry. */
    RETRYING,
    /** Accepted by the mail server. Final. */
    SENT,
    /** The code expired before it could be sent, so sending it would be useless. Final. */
    EXPIRED,
    /** Retries exhausted or permanent error; the record is in the dead-letter topic. Replaying it may still send it. */
    FAILED;

    /** Final states are never sent again, even if Kafka redelivers the event. */
    public boolean isFinal() {
        return this == SENT || this == EXPIRED;
    }
}
