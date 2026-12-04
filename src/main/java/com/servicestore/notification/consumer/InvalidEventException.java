package com.servicestore.notification.consumer;

/** The message can never be processed (bad JSON, missing fields). Not retried; goes straight to the DLT. */
public class InvalidEventException extends RuntimeException {
    public InvalidEventException(String message) {
        super(message);
    }

    public InvalidEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
