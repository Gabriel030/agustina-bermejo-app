package com.red_escuela.backend.academicstructure.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PlanCorrectionConfirmedEvent(UUID eventId, String correlationId, Instant occurredAt, Long correctionId,
                                           String planName, String changeSummary,
                                           List<AffectedStudent> students) implements DeduplicableDomainEvent {

    public enum Effect {
        CAN_NOW_ENROLL,
        NOW_FAILING,
        GRADUATION_BROKEN
    }

    public record AffectedStudent(Long programEnrollmentId, Long programCohortId, Effect effect, String subjectName,
                                  String missingPrerequisiteName) {
    }

    public static PlanCorrectionConfirmedEvent confirmed(Long correctionId, String planName, String changeSummary,
                                                         List<AffectedStudent> students) {
        return new PlanCorrectionConfirmedEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(),
                correctionId, planName, changeSummary, List.copyOf(students));
    }
}
