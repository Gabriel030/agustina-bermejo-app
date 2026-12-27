package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.TooManyRequestsException;

import java.time.Duration;

public class FeedbackRateLimitedException extends TooManyRequestsException {
    private final Duration retryAfter;

    private FeedbackRateLimitedException(Duration retryAfter) {
        super("Se alcanzó el límite de envíos de feedback");
        this.retryAfter = retryAfter;
    }

    public static FeedbackRateLimitedException retryAfter(Duration retryAfter) {
        return new FeedbackRateLimitedException(retryAfter);
    }

    @Override
    public Duration retryAfter() {
        return retryAfter == null ? super.retryAfter() : retryAfter;
    }
}
