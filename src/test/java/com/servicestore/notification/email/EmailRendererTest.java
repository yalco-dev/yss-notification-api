package com.servicestore.notification.email;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import com.servicestore.notification.config.EmailTemplateConfig;
import com.servicestore.notification.config.MailSettings;
import com.servicestore.notification.events.EmailVerificationRequestedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

class EmailRendererTest {

    private static final Instant NOW = Instant.parse("2026-12-04T13:00:00Z");

    private static EmailRenderer renderer(Locale locale) {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        MailSettings settings = new MailSettings("no-reply@service-store.local", "service-store", locale);
        return new EmailRenderer(new EmailTemplateConfig().emailTemplateEngine(messages), messages, settings);
    }

    private static EmailVerificationRequestedEvent event(String username, Instant expiresAt) {
        return new EmailVerificationRequestedEvent(UUID.randomUUID(), NOW, UUID.randomUUID(),
                "ivan@example.com", username, "048391", expiresAt);
    }

    @Test
    void rendersCodeAndRemainingTimeInBothVersions() {
        RenderedEmail email = renderer(Locale.ENGLISH).verificationCode(event("ivan.petrov", NOW.plusSeconds(900)), NOW);

        assertThat(email.subject()).isEqualTo("Your service-store verification code");
        assertThat(email.html()).contains("048391").contains("Hi ivan.petrov,").contains("15 minutes");
        assertThat(email.text()).contains("048391").contains("15 minutes").doesNotContain("<");
    }

    @Test
    void usesSingularForTheLastMinute() {
        RenderedEmail email = renderer(Locale.ENGLISH).verificationCode(event("ivan", NOW.plusSeconds(30)), NOW);
        assertThat(email.text()).contains("expires in 1 minute.");
    }

    @Test
    void escapesUserControlledValuesInHtml() {
        RenderedEmail email = renderer(Locale.ENGLISH).verificationCode(event("<b>x</b>", NOW.plusSeconds(900)), NOW);
        assertThat(email.html()).contains("&lt;b&gt;x&lt;/b&gt;").doesNotContain("<b>x</b>");
    }

    @Test
    void rendersBulgarian() {
        RenderedEmail email = renderer(Locale.of("bg")).verificationCode(event("ivan", NOW.plusSeconds(900)), NOW);
        assertThat(email.subject()).isEqualTo("Вашият код за потвърждение в service-store");
        assertThat(email.text()).contains("15 минути");
    }

    @Test
    void minutesLeftRoundsUpAndNeverDropsBelowOne() {
        assertThat(EmailRenderer.minutesLeft(NOW, NOW.plusSeconds(900))).isEqualTo(15);
        assertThat(EmailRenderer.minutesLeft(NOW, NOW.plusSeconds(61))).isEqualTo(2);
        assertThat(EmailRenderer.minutesLeft(NOW, NOW.plusSeconds(5))).isEqualTo(1);
    }
}
