package com.red_escuela.backend.shared.event;

import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

import java.util.UUID;

public class EventDeadLetterNotFoundException extends NotFoundException implements ReportsErrorCode {
    public EventDeadLetterNotFoundException(UUID publicationId) {
        super("No existe el evento en dead-letter " + publicationId);
    }
}
