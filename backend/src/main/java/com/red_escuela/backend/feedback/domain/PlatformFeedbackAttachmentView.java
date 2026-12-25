package com.red_escuela.backend.feedback.domain;

public record PlatformFeedbackAttachmentView(int position, String contentType, int sizeBytes, boolean uploaded) {
}
