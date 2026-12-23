package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.PayloadTooLargeException;

public class FeedbackAttachmentTooLargeException extends PayloadTooLargeException {
    public FeedbackAttachmentTooLargeException() {
        super("Una imagen de feedback o el total superan el tamaño permitido");
    }
}
