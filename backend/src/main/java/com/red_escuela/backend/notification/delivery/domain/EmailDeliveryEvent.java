package com.red_escuela.backend.notification.delivery.domain;

import java.time.Instant;

public record EmailDeliveryEvent(String providerMessageId, EmailDeliveryEventType type, Instant occurredAt) {
}
