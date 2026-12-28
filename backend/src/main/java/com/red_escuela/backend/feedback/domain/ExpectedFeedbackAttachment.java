package com.red_escuela.backend.feedback.domain;

public record ExpectedFeedbackAttachment(int position, String contentType, int sizeBytes, String sha256) {
}
