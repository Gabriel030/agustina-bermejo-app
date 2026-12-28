package com.red_escuela.backend.feedback.domain;

import java.util.List;
import java.util.UUID;

public record FeedbackDelivery(UUID submissionId, UUID messageId, int attempts, List<FeedbackPendingImage> pendingImages) {
}
