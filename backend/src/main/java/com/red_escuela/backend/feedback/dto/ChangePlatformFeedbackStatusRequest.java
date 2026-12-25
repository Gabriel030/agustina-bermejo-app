package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.shared.validation.SelfValidatingRequest;

public record ChangePlatformFeedbackStatusRequest(PlatformFeedbackStatus status) implements SelfValidatingRequest {
}
