package com.red_escuela.backend.notification.delivery.domain;

import java.time.Instant;

public record WhatsAppDeliveryEvent(String providerMessageId, WhatsAppDeliveryEventType type, Instant occurredAt, String reason) {
}
