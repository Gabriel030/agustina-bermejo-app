package com.red_escuela.backend.chat.dto;

import com.red_escuela.backend.chat.domain.ChatMessageView;

import java.time.Instant;

public record ChatMessageResponse(Long id, long number, Long senderPersonId, String body, Instant sentAt, Instant readAt) {

    public static ChatMessageResponse from(ChatMessageView message) {
        return new ChatMessageResponse(message.id(), message.number(), message.senderPersonId(), message.body(), message.sentAt(), message.readAt());
    }
}
