package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.Map;

public class PlatformFeedbackStatusTransitionInvalidException extends ConflictException implements ReportsErrorDetails {
    private final PlatformFeedbackStatus from;
    private final PlatformFeedbackStatus to;

    private PlatformFeedbackStatusTransitionInvalidException(PlatformFeedbackStatus from, PlatformFeedbackStatus to) {
        super("Un feedback " + from + " no puede pasar a " + to);
        this.from = from;
        this.to = to;
    }

    public static PlatformFeedbackStatusTransitionInvalidException between(PlatformFeedbackStatus from, PlatformFeedbackStatus to) {
        return new PlatformFeedbackStatusTransitionInvalidException(from, to);
    }

    @Override
    public Map<String, Object> details() {
        if (from == null || to == null) {
            return Map.of();
        }
        return Map.of("from", from.name(), "to", to.name());
    }
}
