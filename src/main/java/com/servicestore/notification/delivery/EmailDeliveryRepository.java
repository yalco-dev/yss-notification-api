package com.servicestore.notification.delivery;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailDeliveryRepository extends JpaRepository<EmailDelivery, UUID> {

    /**
     * Creates the row unless one already exists for this event. ON CONFLICT DO NOTHING makes it
     * safe when two consumers race on the same event (e.g. during a rebalance): no exception,
     * no rolled-back transaction; the caller simply loads whichever row won.
     */
    @Modifying
    @Query(value = """
            INSERT INTO email_delivery
                (id, event_id, event_type, user_id, recipient, status, attempts, created_at, updated_at, version)
            VALUES
                (:id, :eventId, :eventType, :userId, :recipient, 'PENDING', 0, :now, :now, 0)
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("eventId") UUID eventId, @Param("eventType") String eventType,
                       @Param("userId") UUID userId, @Param("recipient") String recipient, @Param("now") Instant now);

    Optional<EmailDelivery> findByEventId(UUID eventId);

    @Modifying
    @Query("delete from EmailDelivery d where d.createdAt < :before")
    int deleteCreatedBefore(@Param("before") Instant before);
}
