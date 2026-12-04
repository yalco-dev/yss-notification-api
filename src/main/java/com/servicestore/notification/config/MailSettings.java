package com.servicestore.notification.config;

import java.util.Locale;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Sender identity and language of outgoing emails.
 *
 * @param from          Sender address. In production it must belong to a domain with SPF, DKIM and DMARC set up.
 * @param fromName      Display name shown next to the address.
 * @param defaultLocale Language used while events don't carry the user's preferred language.
 */
@Validated
@ConfigurationProperties(prefix = "app.mail")
public record MailSettings(
        @NotBlank @Email String from,
        @NotBlank String fromName,
        @NotNull Locale defaultLocale) {
}
