package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class PlatformFeedbackNotFoundException extends NotFoundException {
    public PlatformFeedbackNotFoundException() {
        super("El mensaje de feedback todavía no llegó a la central");
    }
}
