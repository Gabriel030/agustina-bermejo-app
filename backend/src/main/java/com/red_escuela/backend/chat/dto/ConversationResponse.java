package com.red_escuela.backend.chat.dto;

import com.red_escuela.backend.chat.domain.ConversationSummary;

import java.time.Instant;

public record ConversationResponse(Long id, Long peerPersonId, String peerName, ChatMessageResponse lastMessage, long unreadCount,
                                   long lastMessageNumber, Instant lastActivityAt) {

    public static ConversationResponse from(ConversationSummary summary) {
        ChatMessageResponse lastMessage = summary.lastMessage() == null ? null : ChatMessageResponse.from(summary.lastMessage());
        return new ConversationResponse(summary.conversationId(), summary.peerPersonId(), summary.peerName(), lastMessage,
                summary.unreadCount(), summary.lastMessageNumber(), summary.lastActivityAt());
    }
}
