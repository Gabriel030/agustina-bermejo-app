package com.red_escuela.backend.billing.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.time.YearMonth;

public record SuspensionLiftedEvent(String correlationId, Instant occurredAt, EnrollmentType enrollmentType, Long enrollmentId, Long studentPersonId,
                                    YearMonth suspendedSince, YearMonth suspendedUntil) implements DomainEvent {

    public enum EnrollmentType {
        COURSE,
        PROGRAM
    }

    public static SuspensionLiftedEvent liftedForCourse(Long courseEnrollmentId, Long studentPersonId, YearMonth suspendedSince, YearMonth suspendedUntil) {
        return new SuspensionLiftedEvent(CorrelationIds.current(), ApplicationTime.instant(), EnrollmentType.COURSE, courseEnrollmentId,
                studentPersonId, suspendedSince, suspendedUntil);
    }

    public static SuspensionLiftedEvent liftedForProgram(Long programEnrollmentId, Long studentPersonId, YearMonth suspendedSince, YearMonth suspendedUntil) {
        return new SuspensionLiftedEvent(CorrelationIds.current(), ApplicationTime.instant(), EnrollmentType.PROGRAM, programEnrollmentId,
                studentPersonId, suspendedSince, suspendedUntil);
    }
}
