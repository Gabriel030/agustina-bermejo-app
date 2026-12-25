package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.shared.validation.SelfValidatingRequest;

public record AddPlatformFeedbackNoteRequest(String body) implements SelfValidatingRequest {
}
