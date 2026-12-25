package com.red_escuela.backend.chat.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class ChatConversationNotFoundException extends NotFoundException {
    public ChatConversationNotFoundException(Long conversationId) {
        super("La conversación " + conversationId + " no existe");
    }
}
