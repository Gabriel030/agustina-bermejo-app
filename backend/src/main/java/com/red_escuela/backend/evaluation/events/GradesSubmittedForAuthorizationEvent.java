package com.red_escuela.backend.evaluation.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;

public record GradesSubmittedForAuthorizationEvent(String correlationId, Instant occurredAt, Long sectionId, String sectionName,
                                                   String gradeTypeLabel, int sequenceNumber) implements DomainEvent {

    public static GradesSubmittedForAuthorizationEvent submittedFor(Long sectionId, String sectionName, String gradeTypeLabel,
                                                                    int sequenceNumber) {
        return new GradesSubmittedForAuthorizationEvent(CorrelationIds.current(), ApplicationTime.instant(), sectionId,
                sectionName, gradeTypeLabel, sequenceNumber);
    }
}
