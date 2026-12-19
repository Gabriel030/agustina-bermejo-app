package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.shared.event.EventDeadLetterEntry;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EventDeadLetterResponse(UUID publicationId, String listenerId, String eventType, int attempts,
                                      OffsetDateTime publicationDate, OffsetDateTime deadLetteredAt) {

    public static EventDeadLetterResponse of(EventDeadLetterEntry entry) {
        return new EventDeadLetterResponse(entry.publicationId(), entry.listenerId(), entry.eventType(), entry.attempts(),
                entry.publicationDate(), entry.deadLetteredAt());
    }
}
