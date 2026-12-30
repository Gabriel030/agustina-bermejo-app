package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackNoteView;

import java.time.Instant;
import java.util.UUID;

public record PlatformFeedbackNoteResponse(UUID id, String body, String authorName, Instant createdAt) {

    public static PlatformFeedbackNoteResponse of(PlatformFeedbackNoteView note) {
        return new PlatformFeedbackNoteResponse(note.id(), note.body(), note.authorName(), note.createdAt());
    }
}
