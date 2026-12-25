package com.red_escuela.backend.feedback.domain;

import java.time.Instant;
import java.util.UUID;

public record PlatformFeedbackSummary(UUID id, Long instituteId, String instituteName, String environment, PlatformFeedbackStatus status,
                                      String title, String activeRole, boolean aboutScreen, String screenPattern, String screenName,
                                      Instant submittedAt) {
}
