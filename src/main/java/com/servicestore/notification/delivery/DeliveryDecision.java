package com.servicestore.notification.delivery;

import java.util.UUID;

/** Outcome of DeliveryTracker.begin(): send now, or skip and why. */
public sealed interface DeliveryDecision {

    record Send(UUID deliveryId, int attempt) implements DeliveryDecision {
    }

    record Skip(String reason) implements DeliveryDecision {
    }
}
