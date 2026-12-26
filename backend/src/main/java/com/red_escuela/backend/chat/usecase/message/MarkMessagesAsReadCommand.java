package com.red_escuela.backend.chat.usecase.message;

public record MarkMessagesAsReadCommand(Long conversationId, long upToNumber) {
}
