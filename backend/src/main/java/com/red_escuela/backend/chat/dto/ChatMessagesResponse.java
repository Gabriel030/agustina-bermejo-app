package com.red_escuela.backend.chat.dto;

import com.red_escuela.backend.chat.domain.ConversationMessages;

import java.util.List;

public record ChatMessagesResponse(List<ChatMessageResponse> content, long lastNumber, long readByPeerUpToNumber) {

    public static ChatMessagesResponse from(ConversationMessages conversationMessages) {
        List<ChatMessageResponse> content = conversationMessages.messages().stream().map(ChatMessageResponse::from).toList();
        return new ChatMessagesResponse(content, conversationMessages.lastNumber(), conversationMessages.readByPeerUpToNumber());
    }
}
