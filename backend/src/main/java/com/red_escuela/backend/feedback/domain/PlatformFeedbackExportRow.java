package com.red_escuela.backend.feedback.domain;

import java.time.Instant;
import java.util.UUID;

public record PlatformFeedbackExportRow(UUID id, String instituteName, String environment, PlatformFeedbackStatus status, Instant submittedAt,
                                        String activeRole, String screenName, String screenPattern, String title, String detail,
                                        String reporterName, String reporterEmail, String appVersion, String backendVersion) {
}
