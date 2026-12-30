package com.red_escuela.backend.billing.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ReenrollmentBlockedByPendingRequestEvent(UUID eventId, String correlationId, Instant occurredAt, Long studentId,
                                                       LocalDate blockedOn) implements DeduplicableDomainEvent {

    public static ReenrollmentBlockedByPendingRequestEvent blockedFor(Long studentId, LocalDate blockedOn) {
        UUID oncePerStudentAndDay = UUID.nameUUIDFromBytes(("reenrollment-blocked:" + studentId + ":" + blockedOn).getBytes(StandardCharsets.UTF_8));
        return new ReenrollmentBlockedByPendingRequestEvent(oncePerStudentAndDay, CorrelationIds.current(), ApplicationTime.instant(), studentId, blockedOn);
    }
}
