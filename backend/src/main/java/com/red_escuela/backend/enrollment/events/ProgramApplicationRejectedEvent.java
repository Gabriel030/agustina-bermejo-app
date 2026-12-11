package com.red_escuela.backend.enrollment.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.util.UUID;

public record ProgramApplicationRejectedEvent(UUID eventId, String correlationId, Instant occurredAt, Long applicationId,
                                              Long studentPersonId, String programName, String reason) implements DeduplicableDomainEvent {

    public static ProgramApplicationRejectedEvent rejectedFor(Long applicationId, Long studentPersonId, String programName, String reason) {
        return new ProgramApplicationRejectedEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(),
                applicationId, studentPersonId, programName, reason);
    }
}
