package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.dto.ReviewConversationRequest;

public record ReviewConversationCommand(Long conversationId, ReviewConversationRequest request) {
}
