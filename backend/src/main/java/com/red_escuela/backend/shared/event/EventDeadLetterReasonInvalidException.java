package com.red_escuela.backend.shared.event;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class EventDeadLetterReasonInvalidException extends BadRequestException {
    public EventDeadLetterReasonInvalidException() {
        super("El motivo del reenvío debe tener entre 5 y 500 caracteres");
    }
}
