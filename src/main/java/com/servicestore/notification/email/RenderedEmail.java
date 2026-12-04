package com.servicestore.notification.email;

/** A ready-to-send email: both versions are sent together, the mail client shows the best one it supports. */
public record RenderedEmail(String subject, String html, String text) {

    @Override
    public String toString() {
        return "RenderedEmail[subject=" + subject + "]"; // bodies contain the code
    }
}
