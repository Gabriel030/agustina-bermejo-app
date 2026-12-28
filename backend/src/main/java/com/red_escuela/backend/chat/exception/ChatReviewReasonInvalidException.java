package com.red_escuela.backend.chat.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ChatReviewReasonInvalidException extends BadRequestException {
    public ChatReviewReasonInvalidException() {
        super("El motivo para revisar una conversación debe tener entre 10 y 500 caracteres");
    }
}
