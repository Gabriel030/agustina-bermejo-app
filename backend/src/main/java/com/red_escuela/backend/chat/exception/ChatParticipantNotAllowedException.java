package com.red_escuela.backend.chat.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ChatParticipantNotAllowedException extends UnprocessableEntityException {
    public ChatParticipantNotAllowedException() {
        super("No podés iniciar una conversación con esa persona");
    }
}
