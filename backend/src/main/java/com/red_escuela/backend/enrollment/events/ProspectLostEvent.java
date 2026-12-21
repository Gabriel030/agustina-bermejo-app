package com.red_escuela.backend.enrollment.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;

public record ProspectLostEvent(String correlationId, Instant occurredAt, Long studentId) implements DomainEvent {

    public static ProspectLostEvent lost(Long studentId) {
        return new ProspectLostEvent(CorrelationIds.current(), ApplicationTime.instant(), studentId);
    }
}
