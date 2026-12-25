package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;

public record ListPlatformFeedbackCommand(PlatformFeedbackFilter filter, String sort, int page, int size) {
}
