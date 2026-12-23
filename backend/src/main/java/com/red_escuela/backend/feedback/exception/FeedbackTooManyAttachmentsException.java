package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class FeedbackTooManyAttachmentsException extends UnprocessableEntityException {
    public FeedbackTooManyAttachmentsException() {
        super("Un feedback admite como máximo tres imágenes");
    }
}
