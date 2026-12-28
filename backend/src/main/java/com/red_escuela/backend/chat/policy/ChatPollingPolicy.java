package com.red_escuela.backend.chat.policy;

public final class ChatPollingPolicy {

    public static final int DEFAULT_MESSAGE_LIMIT = 50;
    public static final int MAX_MESSAGE_LIMIT = 100;
    public static final int MAX_CONVERSATION_PAGE_SIZE = 50;

    private ChatPollingPolicy() {
    }

    public static int boundedMessageLimit(int requestedLimit) {
        return Math.min(Math.max(requestedLimit, 1), MAX_MESSAGE_LIMIT);
    }

    public static int boundedConversationPageSize(int requestedSize) {
        return Math.min(Math.max(requestedSize, 1), MAX_CONVERSATION_PAGE_SIZE);
    }
}
