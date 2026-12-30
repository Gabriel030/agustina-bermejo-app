package com.red_escuela.backend.feedback.policy;

import java.time.Duration;
import java.util.List;

public final class FeedbackUploadBackoff {

    public static final Duration CREDENTIAL_REJECTED_WAIT = Duration.ofHours(6);

    private static final List<Duration> STEPS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(30), Duration.ofHours(2), Duration.ofHours(6));

    private FeedbackUploadBackoff() {
    }

    public static Duration waitAfterFailureNumber(int failureNumber, Duration retryAfter) {
        int index = Math.min(Math.max(failureNumber, 1), STEPS.size()) - 1;
        Duration scheduled = STEPS.get(index);
        return retryAfter.compareTo(scheduled) > 0 ? retryAfter : scheduled;
    }
}
