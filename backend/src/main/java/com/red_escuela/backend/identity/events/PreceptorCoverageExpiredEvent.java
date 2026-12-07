package com.red_escuela.backend.identity.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PreceptorCoverageExpiredEvent(UUID eventId, String correlationId, Instant occurredAt, Long coverageId,
                                            Long holderPersonId, String holderName, String replacementName, LocalDate endsOn,
                                            int targetCount) implements DeduplicableDomainEvent {

    public static PreceptorCoverageExpiredEvent of(Long coverageId, Long holderPersonId, String holderName,
                                                   String replacementName, LocalDate endsOn, int targetCount) {
        return new PreceptorCoverageExpiredEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(),
                coverageId, holderPersonId, holderName, replacementName, endsOn, targetCount);
    }
}
