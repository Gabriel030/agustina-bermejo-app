package com.red_escuela.backend.notification.delivery.domain;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.util.UUID;

public record EmailUndeliverableEvent(UUID eventId, String correlationId, Instant occurredAt, Long personId,
                                      EmailDeliveryEventType reportedAs) implements DeduplicableDomainEvent {

    public static EmailUndeliverableEvent reportedFor(Long personId, EmailDeliveryEventType reportedAs) {
        return new EmailUndeliverableEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(), personId, reportedAs);
    }
}
