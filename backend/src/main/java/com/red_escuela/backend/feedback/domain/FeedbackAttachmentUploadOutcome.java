package com.red_escuela.backend.feedback.domain;

import java.time.Duration;
import java.util.Set;

public record FeedbackAttachmentUploadOutcome(Kind kind, Duration retryAfter) {

    private static final Set<Integer> STORED = Set.of(200, 201);
    private static final Set<Integer> CREDENTIAL_REFUSED = Set.of(401, 403);
    private static final Set<Integer> DEFINITIVELY_REFUSED = Set.of(400, 413, 415, 422);

    public enum Kind {
        UPLOADED,
        RETRY_LATER,
        CREDENTIAL_REJECTED,
        REJECTED
    }

    public static FeedbackAttachmentUploadOutcome ofHttpStatus(int statusCode, Duration retryAfter) {
        if (STORED.contains(statusCode)) {
            return new FeedbackAttachmentUploadOutcome(Kind.UPLOADED, Duration.ZERO);
        }
        if (CREDENTIAL_REFUSED.contains(statusCode)) {
            return new FeedbackAttachmentUploadOutcome(Kind.CREDENTIAL_REJECTED, Duration.ZERO);
        }
        if (DEFINITIVELY_REFUSED.contains(statusCode)) {
            return new FeedbackAttachmentUploadOutcome(Kind.REJECTED, Duration.ZERO);
        }
        return retryLater(retryAfter);
    }

    public static FeedbackAttachmentUploadOutcome retryLater(Duration retryAfter) {
        return new FeedbackAttachmentUploadOutcome(Kind.RETRY_LATER, retryAfter);
    }
}
