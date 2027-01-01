package com.red_escuela.backend.enrollment.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.time.LocalDateTime;

public record CourseSeatHeldForPaymentEvent(String correlationId, Instant occurredAt, Long enrollmentId, Long studentPersonId, String courseName,
                                           LocalDateTime dueAt)
        implements DomainEvent {

    public static CourseSeatHeldForPaymentEvent heldFor(Long enrollmentId, Long studentPersonId, String courseName, LocalDateTime dueAt) {
        return new CourseSeatHeldForPaymentEvent(CorrelationIds.current(), ApplicationTime.instant(), enrollmentId, studentPersonId, courseName, dueAt);
    }
}
