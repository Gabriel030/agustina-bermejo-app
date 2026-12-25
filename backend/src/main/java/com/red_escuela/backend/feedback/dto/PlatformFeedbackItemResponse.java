package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackSummary;

import java.time.Instant;
import java.util.UUID;

public record PlatformFeedbackItemResponse(UUID id, Long instituteId, String instituteName, String environment, PlatformFeedbackStatus status,
                                           String title, String activeRole, boolean aboutScreen, String screenPattern, String screenName,
                                           Instant submittedAt) {

    public static PlatformFeedbackItemResponse of(PlatformFeedbackSummary summary) {
        return new PlatformFeedbackItemResponse(summary.id(), summary.instituteId(), summary.instituteName(), summary.environment(), summary.status(),
                summary.title(), summary.activeRole(), summary.aboutScreen(), summary.screenPattern(), summary.screenName(), summary.submittedAt());
    }
}
