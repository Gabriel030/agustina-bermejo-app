package com.red_escuela.backend.enrollment.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.util.UUID;

public record PlanTransitionBatchSuggestedEvent(UUID eventId, String correlationId, Instant occurredAt, Long batchId,
                                                String fromPlanName, String toPlanName,
                                                long outOfTermStudents) implements DeduplicableDomainEvent {

    public static PlanTransitionBatchSuggestedEvent suggested(Long batchId, String fromPlanName, String toPlanName,
                                                              long outOfTermStudents) {
        return new PlanTransitionBatchSuggestedEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(),
                batchId, fromPlanName, toPlanName, outOfTermStudents);
    }
}
