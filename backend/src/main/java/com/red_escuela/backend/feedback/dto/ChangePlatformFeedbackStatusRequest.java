package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;

public record ChangePlatformFeedbackStatusRequest(PlatformFeedbackStatus status) {
}
