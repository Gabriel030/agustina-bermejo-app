package com.red_escuela.backend.feedback.domain;

import java.util.UUID;

public record FeedbackSubmissionReceipt(UUID id, FeedbackStatus status, boolean alreadyReceived) {

    public static FeedbackSubmissionReceipt created(UUID id, FeedbackStatus status) {
        return new FeedbackSubmissionReceipt(id, status, false);
    }

    public static FeedbackSubmissionReceipt existing(UUID id, FeedbackStatus status) {
        return new FeedbackSubmissionReceipt(id, status, true);
    }
}
