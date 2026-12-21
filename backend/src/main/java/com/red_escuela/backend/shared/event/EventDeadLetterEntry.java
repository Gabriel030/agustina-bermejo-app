package com.red_escuela.backend.shared.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EventDeadLetterEntry(UUID publicationId, String listenerId, String eventType, int attempts,
                                   OffsetDateTime publicationDate, OffsetDateTime deadLetteredAt) {
}
