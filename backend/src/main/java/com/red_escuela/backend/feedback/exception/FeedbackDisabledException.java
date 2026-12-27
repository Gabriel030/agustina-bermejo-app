package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class FeedbackDisabledException extends NotFoundException {
    public FeedbackDisabledException() {
        super("El feedback está desactivado en esta instalación");
    }
}
