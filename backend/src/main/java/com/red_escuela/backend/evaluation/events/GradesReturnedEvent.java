package com.red_escuela.backend.evaluation.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;

public record GradesReturnedEvent(String correlationId, Instant occurredAt, Long sectionId, String sectionName,
                                  String gradeTypeLabel, int sequenceNumber, String reason, Long teacherPersonId) implements DomainEvent {

    public static GradesReturnedEvent returnedFor(Long sectionId, String sectionName, String gradeTypeLabel, int sequenceNumber,
                                                  String reason, Long teacherPersonId) {
        return new GradesReturnedEvent(CorrelationIds.current(), ApplicationTime.instant(), sectionId, sectionName,
                gradeTypeLabel, sequenceNumber, reason, teacherPersonId);
    }
}
