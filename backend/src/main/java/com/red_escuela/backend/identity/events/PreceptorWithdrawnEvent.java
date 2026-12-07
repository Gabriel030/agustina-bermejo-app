package com.red_escuela.backend.identity.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PreceptorWithdrawnEvent(UUID eventId, String correlationId, Instant occurredAt, Long personId,
                                      String preceptorName, List<OrphanedPreceptorAssignment> orphanedAssignments)
        implements DeduplicableDomainEvent {

    public static PreceptorWithdrawnEvent of(Long personId, String preceptorName,
                                             List<OrphanedPreceptorAssignment> orphanedAssignments) {
        return new PreceptorWithdrawnEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(),
                personId, preceptorName, List.copyOf(orphanedAssignments));
    }
}
