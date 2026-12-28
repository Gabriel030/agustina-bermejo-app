package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatusChange;

import java.time.Instant;
import java.util.UUID;

public record PlatformFeedbackStatusResponse(UUID id, PlatformFeedbackStatus status, Instant statusChangedAt) {

    public static PlatformFeedbackStatusResponse of(PlatformFeedbackStatusChange change) {
        return new PlatformFeedbackStatusResponse(change.id(), change.status(), change.statusChangedAt());
    }
}
