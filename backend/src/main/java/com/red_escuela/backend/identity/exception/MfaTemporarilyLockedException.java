package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.TooManyRequestsException;

import java.time.Duration;

public class MfaTemporarilyLockedException extends TooManyRequestsException {
    private final Duration retryAfter;

    public MfaTemporarilyLockedException(Duration retryAfter) {
        this.retryAfter = retryAfter;
    }

    @Override
    public Duration retryAfter() {
        return retryAfter != null ? retryAfter : super.retryAfter();
    }
}
