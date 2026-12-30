package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;

import java.util.UUID;

public record ChangePlatformFeedbackStatusCommand(UUID feedbackId, PlatformFeedbackStatus status) {
}
