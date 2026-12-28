package com.red_escuela.backend.feedback.domain;

import java.time.Instant;
import java.util.UUID;

public record PlatformFeedbackStatusChange(UUID id, PlatformFeedbackStatus status, Instant statusChangedAt) {
}
