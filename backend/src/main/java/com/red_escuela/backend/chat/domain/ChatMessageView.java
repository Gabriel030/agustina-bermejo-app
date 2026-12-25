package com.red_escuela.backend.chat.domain;

import com.red_escuela.backend.chat.entity.ChatMessage;

import java.time.Instant;

public record ChatMessageView(Long id, long number, Long senderPersonId, String body, Instant sentAt, Instant readAt) {

    public static ChatMessageView from(ChatMessage message) {
        return new ChatMessageView(message.getId(), message.getNumber(), message.getSenderPersonId(), message.getBody(),
                message.getSentAt(), message.getReadAt());
    }
}
