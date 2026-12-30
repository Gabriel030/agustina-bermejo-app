package com.red_escuela.backend.chat.domain;

import java.util.List;

public record ConversationMessages(List<ChatMessageView> messages, long lastNumber, long readByPeerUpToNumber) {

    public ConversationMessages {
        messages = List.copyOf(messages);
    }
}
