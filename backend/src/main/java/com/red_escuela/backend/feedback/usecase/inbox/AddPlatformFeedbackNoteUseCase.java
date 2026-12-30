package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackNoteView;

public interface AddPlatformFeedbackNoteUseCase {
    PlatformFeedbackNoteView addPlatformFeedbackNote(AddPlatformFeedbackNoteCommand command);
}
