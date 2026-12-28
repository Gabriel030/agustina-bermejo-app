package com.red_escuela.backend.chat.usecase.message;

public record ListMessagesCommand(Long conversationId, long afterNumber, int limit) {
}
