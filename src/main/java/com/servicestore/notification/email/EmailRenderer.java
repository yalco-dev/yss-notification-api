package com.servicestore.notification.email;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

import com.servicestore.notification.config.MailSettings;
import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

/** Builds email content from Thymeleaf templates and translated texts. */
@Component
public class EmailRenderer {

    private final SpringTemplateEngine templateEngine;
    private final MessageSource messages;
    private final MailSettings settings;

    public EmailRenderer(SpringTemplateEngine emailTemplateEngine, MessageSource messages, MailSettings settings) {
        this.templateEngine = emailTemplateEngine;
        this.messages = messages;
        this.settings = settings;
    }

    public RenderedEmail verificationCode(EmailVerificationRequestedEvent event, Instant now) {
        Locale locale = settings.defaultLocale();
        Context context = new Context(locale, Map.of(
                "username", event.username(),
                "code", event.code(),
                "minutesLeft", minutesLeft(now, event.expiresAt())));
        return new RenderedEmail(
                messages.getMessage("email.verification.subject", null, locale),
                templateEngine.process("verification-code.html", context),
                templateEngine.process("verification-code.txt", context));
    }

    /**
     * Minutes left at the moment of sending, rounded up, at least 1. Computed from expiresAt rather
     * than assuming "15", so a delayed email (retries, backlog) still tells the truth.
     */
    static long minutesLeft(Instant now, Instant expiresAt) {
        long seconds = Duration.between(now, expiresAt).toSeconds();
        return Math.max(1, (seconds + 59) / 60);
    }
}
