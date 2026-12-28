package com.red_escuela.backend.enrollment.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;
import java.time.Instant;
import java.util.UUID;

public record EnrollmentPlanTransitionedEvent(UUID eventId, String correlationId, Instant occurredAt,
                                              Long programEnrollmentId, Long studentPersonId,
                                              String toPlanName) implements DeduplicableDomainEvent {

    public static EnrollmentPlanTransitionedEvent transitioned(Long programEnrollmentId, Long studentPersonId,
                                                               String toPlanName) {
        return new EnrollmentPlanTransitionedEvent(UUID.randomUUID(), CorrelationIds.current(),
                ApplicationTime.instant(), programEnrollmentId, studentPersonId, toPlanName);
    }
}
