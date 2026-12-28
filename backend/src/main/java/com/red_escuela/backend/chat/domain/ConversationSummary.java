package com.red_escuela.backend.chat.domain;

import java.time.Instant;

public record ConversationSummary(Long conversationId, Long peerPersonId, String peerName, ChatMessageView lastMessage,
                                  long unreadCount, long lastMessageNumber, Instant lastActivityAt) {
}
