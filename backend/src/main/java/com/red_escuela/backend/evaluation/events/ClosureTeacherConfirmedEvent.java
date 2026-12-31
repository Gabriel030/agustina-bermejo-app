package com.red_escuela.backend.evaluation.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;

public record ClosureTeacherConfirmedEvent(String correlationId, Instant occurredAt, Long closureId) implements DomainEvent {

    public static ClosureTeacherConfirmedEvent of(Long closureId) {
        return new ClosureTeacherConfirmedEvent(CorrelationIds.current(), ApplicationTime.instant(), closureId);
    }
}
