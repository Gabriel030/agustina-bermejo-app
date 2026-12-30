package com.red_escuela.backend.chat.usecase.message;

import com.red_escuela.backend.chat.dto.SendChatMessageRequest;

public record SendMessageCommand(Long conversationId, SendChatMessageRequest request) {
}
