package com.red_escuela.backend.feedback.domain;

public enum PlatformFeedbackStatus {
    NEW,
    SEEN,
    RESOLVED;

    public boolean canMoveTo(PlatformFeedbackStatus target) {
        return switch (this) {
            case NEW -> target == SEEN;
            case SEEN -> target == NEW || target == RESOLVED;
            case RESOLVED -> target == SEEN;
        };
    }
}
