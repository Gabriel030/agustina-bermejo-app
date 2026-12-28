package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class FeedbackAttachmentMismatchException extends UnprocessableEntityException {
    public FeedbackAttachmentMismatchException() {
        super("La imagen no coincide con la declarada en el mensaje de feedback");
    }
}
