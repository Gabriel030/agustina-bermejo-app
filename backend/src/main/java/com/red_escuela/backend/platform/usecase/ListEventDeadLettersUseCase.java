package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.shared.event.EventDeadLetterEntry;

import java.util.List;

public interface ListEventDeadLettersUseCase {
    List<EventDeadLetterEntry> listEventDeadLetters();
}
