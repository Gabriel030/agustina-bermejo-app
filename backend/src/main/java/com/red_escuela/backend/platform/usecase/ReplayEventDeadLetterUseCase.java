package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.shared.event.EventDeadLetterEntry;

import java.util.UUID;

public interface ReplayEventDeadLetterUseCase {
    EventDeadLetterEntry replayEventDeadLetter(UUID publicationId, String reason);
}
