package com.servicestore.notification.email;

import java.nio.charset.StandardCharsets;

import com.servicestore.notification.config.MailSettings;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Sends a multipart email (plain text + HTML) over SMTP.
 * Throws Spring's MailException subtypes:
 *  - MailSendException / MailAuthenticationException: server problem, worth retrying
 *  - MailPreparationException / MailParseException: the message itself is broken, retrying won't help
 */
@Component
public class EmailSender {

    private final JavaMailSender mailSender;
    private final MailSettings settings;

    public EmailSender(JavaMailSender mailSender, MailSettings settings) {
        this.mailSender = mailSender;
        this.settings = settings;
    }

    public void send(String to, RenderedEmail email) {
        // The preparator style lets Spring wrap any exception from building the message
        // into MailPreparationException automatically.
        mailSender.send(mimeMessage -> {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(settings.from(), settings.fromName());
            helper.setTo(to);
            helper.setSubject(email.subject());
            helper.setText(email.text(), email.html());
        });
    }
}
