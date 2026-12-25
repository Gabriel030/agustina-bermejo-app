package com.red_escuela.backend.feedback.domain;

public record PlatformFeedbackQuery(PlatformFeedbackFilter filter, PlatformFeedbackSort sort, int page, int size) {
}
