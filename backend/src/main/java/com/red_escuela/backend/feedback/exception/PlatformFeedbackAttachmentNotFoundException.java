package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class PlatformFeedbackAttachmentNotFoundException extends NotFoundException {
    public PlatformFeedbackAttachmentNotFoundException() {
        super("La imagen del feedback no existe o todavía no llegó");
    }
}
