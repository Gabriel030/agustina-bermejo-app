package com.red_escuela.backend.feedback.domain;

import java.time.LocalDate;

public record PlatformFeedbackFilter(PlatformFeedbackStatus status, Long instituteId, String environment, String role, String screenPattern,
                                     LocalDate from, LocalDate to, String text) {

    public PlatformFeedbackFilter withoutStatus() {
        return new PlatformFeedbackFilter(null, instituteId, environment, role, screenPattern, from, to, text);
    }

    public PlatformFeedbackFilter withStatus(PlatformFeedbackStatus statusToFilter) {
        return new PlatformFeedbackFilter(statusToFilter, instituteId, environment, role, screenPattern, from, to, text);
    }
}
