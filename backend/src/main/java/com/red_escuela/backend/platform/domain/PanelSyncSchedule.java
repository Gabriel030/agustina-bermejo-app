package com.red_escuela.backend.platform.domain;

import java.time.Duration;
import java.time.Instant;

public class PanelSyncSchedule {

    public static final Duration MIN_INTERVAL = Duration.ofSeconds(60);
    public static final Duration MAX_INTERVAL = Duration.ofHours(1);

    private static final Duration FIRST_RETRY_DELAY = Duration.ofSeconds(30);

    private final Duration maxRetryDelay;

    private Instant nextAttemptAt = Instant.MIN;
    private int consecutiveFailures;

    public PanelSyncSchedule(Duration maxRetryDelay) {
        this.maxRetryDelay = maxRetryDelay;
    }

    public synchronized boolean isDue(Instant now) {
        return !now.isBefore(nextAttemptAt);
    }

    public synchronized void recordSuccess(Instant now, Duration requestedInterval) {
        consecutiveFailures = 0;
        nextAttemptAt = now.plus(clamp(requestedInterval));
    }

    public synchronized void expedite(Instant now) {
        nextAttemptAt = now;
    }

    public synchronized void recordFailure(Instant now) {
        consecutiveFailures++;
        long multiplier = 1L << Math.min(consecutiveFailures - 1, 20);
        Duration delay = FIRST_RETRY_DELAY.multipliedBy(multiplier);
        nextAttemptAt = now.plus(delay.compareTo(maxRetryDelay) > 0 ? maxRetryDelay : delay);
    }

    public synchronized int consecutiveFailures() {
        return consecutiveFailures;
    }

    private static Duration clamp(Duration requested) {
        if (requested.compareTo(MIN_INTERVAL) < 0) {
            return MIN_INTERVAL;
        }
        if (requested.compareTo(MAX_INTERVAL) > 0) {
            return MAX_INTERVAL;
        }
        return requested;
    }
}
