package com.servicestore.notification.delivery;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The delivery log contains email addresses (personal data), so it's kept only as long as it's
 * useful for deduplication and troubleshooting. Kafka redelivers within minutes, not weeks.
 */
@Component
public class DeliveryCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(DeliveryCleanupJob.class);

    private final EmailDeliveryRepository repository;
    private final Clock clock;
    private final Duration retention;

    public DeliveryCleanupJob(EmailDeliveryRepository repository, Clock clock,
                              @Value("${app.delivery.retention:P30D}") Duration retention) {
        this.repository = repository;
        this.clock = clock;
        this.retention = retention;
    }

    @Scheduled(cron = "${app.delivery.cleanup-cron:0 30 3 * * *}")
    @Transactional
    public void deleteOldDeliveries() {
        Instant cutoff = clock.instant().minus(retention);
        int deleted = repository.deleteCreatedBefore(cutoff);
        if (deleted > 0) {
            log.info("Deleted {} email delivery records older than {}", deleted, retention);
        }
    }
}
