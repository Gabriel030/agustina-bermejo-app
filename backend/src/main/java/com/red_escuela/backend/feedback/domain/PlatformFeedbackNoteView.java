package com.red_escuela.backend.feedback.domain;

import java.time.Instant;
import java.util.UUID;

public record PlatformFeedbackNoteView(UUID id, String body, String authorName, Instant createdAt) {
}
