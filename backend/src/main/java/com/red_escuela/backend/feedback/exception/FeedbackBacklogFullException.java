package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.TooManyRequestsException;

public class FeedbackBacklogFullException extends TooManyRequestsException {
    public FeedbackBacklogFullException() {
        super("Hay demasiado feedback pendiente de entrega");
    }
}
