package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.FeedbackSubmissionReceipt;

import java.util.UUID;

public record SubmitFeedbackResponse(UUID id, String status) {

    public static SubmitFeedbackResponse from(FeedbackSubmissionReceipt receipt) {
        return new SubmitFeedbackResponse(receipt.id(), receipt.status().name());
    }
}
