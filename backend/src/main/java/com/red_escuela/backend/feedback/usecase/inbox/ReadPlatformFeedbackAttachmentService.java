package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackAttachmentContent;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackAttachmentNotFoundException;
import com.red_escuela.backend.feedback.policy.FeedbackSubmissionPolicy;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackAttachmentReader;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class ReadPlatformFeedbackAttachmentService implements ReadPlatformFeedbackAttachmentUseCase {

    private final PlatformFeedbackAttachmentReader platformFeedbackAttachmentReader;

    public ReadPlatformFeedbackAttachmentService(PlatformFeedbackAttachmentReader platformFeedbackAttachmentReader) {
        this.platformFeedbackAttachmentReader = platformFeedbackAttachmentReader;
    }

    @Override
    public PlatformFeedbackAttachmentContent readPlatformFeedbackAttachment(ReadPlatformFeedbackAttachmentCommand command) {
        boolean validPosition = command.position() >= 1 && command.position() <= FeedbackSubmissionPolicy.MAX_IMAGES;
        if (!validPosition) {
            throw new PlatformFeedbackAttachmentNotFoundException();
        }
        return platformFeedbackAttachmentReader.readAttachment(command.feedbackId(), (short) command.position());
    }
}
