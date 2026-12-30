package com.red_escuela.backend.feedback.usecase.inbox;

import java.util.UUID;

public record AddPlatformFeedbackNoteCommand(UUID feedbackId, String body) {
}
