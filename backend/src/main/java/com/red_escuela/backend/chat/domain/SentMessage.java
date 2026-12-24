package com.red_escuela.backend.chat.domain;

public record SentMessage(ChatMessageView message, boolean alreadyReceived) {

    public static SentMessage created(ChatMessageView message) {
        return new SentMessage(message, false);
    }

    public static SentMessage existing(ChatMessageView message) {
        return new SentMessage(message, true);
    }
}
