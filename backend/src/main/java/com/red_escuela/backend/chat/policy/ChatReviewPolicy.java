package com.red_escuela.backend.chat.policy;

import com.red_escuela.backend.chat.exception.ChatReviewReasonInvalidException;

public final class ChatReviewPolicy {

    public static final int REASON_MIN_LENGTH = 10;
    public static final int REASON_MAX_LENGTH = 500;

    private ChatReviewPolicy() {
    }

    public static String requireValidReason(String reason) {
        String stripped = reason == null ? "" : reason.strip();
        if (stripped.length() < REASON_MIN_LENGTH || stripped.length() > REASON_MAX_LENGTH) {
            throw new ChatReviewReasonInvalidException();
        }
        return stripped;
    }
}
