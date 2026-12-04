package com.servicestore.notification.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    /** Injected instead of calling Instant.now(), so tests can control time (e.g. code expiry). */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
