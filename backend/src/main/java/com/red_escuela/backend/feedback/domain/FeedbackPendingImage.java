package com.red_escuela.backend.feedback.domain;

import java.util.UUID;

public record FeedbackPendingImage(UUID attachmentId, short position, String storagePath, String contentType, String sha256) {
}
