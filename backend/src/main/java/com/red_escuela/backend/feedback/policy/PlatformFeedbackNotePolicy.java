package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.exception.PlatformFeedbackRequestInvalidException;

public final class PlatformFeedbackNotePolicy {
    public static final int BODY_MAX = 1000;

    private PlatformFeedbackNotePolicy() {
    }

    public static String requireValidBody(String body) {
        String stripped = body == null ? "" : body.strip();
        if (stripped.isEmpty() || stripped.length() > BODY_MAX) {
            throw PlatformFeedbackRequestInvalidException.ofField("body");
        }
        return stripped;
    }
}
