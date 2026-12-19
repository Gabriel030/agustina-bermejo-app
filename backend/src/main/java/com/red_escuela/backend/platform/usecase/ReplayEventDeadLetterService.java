package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.event.EventDeadLetterEntry;
import com.red_escuela.backend.shared.event.service.EventDeadLetterReplayer;

import java.util.UUID;

@UseCase
public class ReplayEventDeadLetterService implements ReplayEventDeadLetterUseCase {

    private final EventDeadLetterReplayer deadLetterReplayer;

    public ReplayEventDeadLetterService(EventDeadLetterReplayer deadLetterReplayer) {
        this.deadLetterReplayer = deadLetterReplayer;
    }

    @Override
    public EventDeadLetterEntry replayEventDeadLetter(UUID publicationId, String reason) {
        return deadLetterReplayer.replay(publicationId, reason);
    }
}
