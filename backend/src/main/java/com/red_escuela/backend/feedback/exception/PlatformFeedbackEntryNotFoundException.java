package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class PlatformFeedbackEntryNotFoundException extends NotFoundException {
    public PlatformFeedbackEntryNotFoundException() {
        super("El feedback no existe en la bandeja");
    }
}
