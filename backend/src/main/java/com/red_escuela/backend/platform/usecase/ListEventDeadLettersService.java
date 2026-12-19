package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.event.EventDeadLetterEntry;
import com.red_escuela.backend.shared.event.service.EventDeadLetterReplayer;

import java.util.List;

@UseCase
public class ListEventDeadLettersService implements ListEventDeadLettersUseCase {

    private final EventDeadLetterReplayer deadLetterReplayer;

    public ListEventDeadLettersService(EventDeadLetterReplayer deadLetterReplayer) {
        this.deadLetterReplayer = deadLetterReplayer;
    }

    @Override
    public List<EventDeadLetterEntry> listEventDeadLetters() {
        return deadLetterReplayer.list();
    }
}
