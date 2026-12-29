package com.red_escuela.backend.billing.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record EnrollmentSuspendedEvent(UUID eventId, String correlationId, Instant occurredAt, SuspensionLiftedEvent.EnrollmentType enrollmentType,
                                       Long enrollmentId, Long studentPersonId, String enrollmentName,
                                       List<Money> overdueAmounts) implements DeduplicableDomainEvent {

    public static EnrollmentSuspendedEvent suspended(SuspensionLiftedEvent.EnrollmentType enrollmentType, Long enrollmentId, Long studentPersonId,
                                                     String enrollmentName, List<Money> overdueAmounts) {
        return new EnrollmentSuspendedEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(), enrollmentType, enrollmentId,
                studentPersonId, enrollmentName, overdueAmounts);
    }
}
