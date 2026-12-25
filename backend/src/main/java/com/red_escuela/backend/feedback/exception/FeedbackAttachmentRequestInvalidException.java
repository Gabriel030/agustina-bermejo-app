package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class FeedbackAttachmentRequestInvalidException extends BadRequestException {
    public FeedbackAttachmentRequestInvalidException() {
        super("Faltan o son inválidos la posición, el tipo de contenido o el sha256 de la imagen de feedback");
    }
}
