package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackNoteView;
import com.red_escuela.backend.feedback.policy.PlatformFeedbackNotePolicy;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackNoteAdder;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class AddPlatformFeedbackNoteService implements AddPlatformFeedbackNoteUseCase {

    private final PlatformFeedbackNoteAdder platformFeedbackNoteAdder;

    public AddPlatformFeedbackNoteService(PlatformFeedbackNoteAdder platformFeedbackNoteAdder) {
        this.platformFeedbackNoteAdder = platformFeedbackNoteAdder;
    }

    @Override
    public PlatformFeedbackNoteView addPlatformFeedbackNote(AddPlatformFeedbackNoteCommand command) {
        String body = PlatformFeedbackNotePolicy.requireValidBody(command.body());
        return platformFeedbackNoteAdder.addNote(command.feedbackId(), body);
    }
}
