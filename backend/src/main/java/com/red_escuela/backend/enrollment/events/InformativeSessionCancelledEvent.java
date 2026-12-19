package com.red_escuela.backend.enrollment.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InformativeSessionCancelledEvent(UUID eventId, String correlationId, Instant occurredAt, Long sessionId, String title,
                                               LocalDateTime scheduledAt, String reason, List<Long> registeredPersonIds) implements DeduplicableDomainEvent {

    public static InformativeSessionCancelledEvent cancelled(Long sessionId, String title, LocalDateTime scheduledAt, String reason,
                                                         List<Long> registeredPersonIds) {
        return new InformativeSessionCancelledEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(),
                sessionId, title, scheduledAt, reason, List.copyOf(registeredPersonIds));
    }
}
