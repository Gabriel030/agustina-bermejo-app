package com.red_escuela.backend.platform.domain;

import java.time.Duration;

public final class OutboxBackoff {

    public static final Duration FIRST_DELAY = Duration.ofMinutes(1);
    public static final Duration MAX_DELAY = Duration.ofHours(6);

    private static final int MAX_DOUBLINGS = 20;

    private OutboxBackoff() {
    }

    public static Duration delayAfterFailedAttempts(int failedAttempts) {
        int doublings = Math.min(Math.max(failedAttempts - 1, 0), MAX_DOUBLINGS);
        Duration delay = FIRST_DELAY.multipliedBy(1L << doublings);
        return delay.compareTo(MAX_DELAY) > 0 ? MAX_DELAY : delay;
    }
}
