package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.dto.EventDeadLetterResponse;
import com.red_escuela.backend.platform.dto.ReplayEventDeadLetterRequest;
import com.red_escuela.backend.platform.usecase.ListEventDeadLettersUseCase;
import com.red_escuela.backend.platform.usecase.ReplayEventDeadLetterUseCase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class PlatformEventDeadLetterController {

    private final ListEventDeadLettersUseCase listEventDeadLetters;
    private final ReplayEventDeadLetterUseCase replayEventDeadLetter;

    public PlatformEventDeadLetterController(ListEventDeadLettersUseCase listEventDeadLetters,
                                             ReplayEventDeadLetterUseCase replayEventDeadLetter) {
        this.listEventDeadLetters = listEventDeadLetters;
        this.replayEventDeadLetter = replayEventDeadLetter;
    }

    @GetMapping("/platform/event-dead-letters")
    public List<EventDeadLetterResponse> listEventDeadLetters() {
        return listEventDeadLetters.listEventDeadLetters().stream().map(EventDeadLetterResponse::of).toList();
    }

    @PostMapping("/platform/event-dead-letters/{publicationId}/replay")
    public EventDeadLetterResponse replayEventDeadLetter(
            @PathVariable UUID publicationId, @Valid @RequestBody ReplayEventDeadLetterRequest request) {
        return EventDeadLetterResponse.of(replayEventDeadLetter.replayEventDeadLetter(publicationId, request.reason()));
    }
}
