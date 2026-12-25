package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackAttachmentContent;

public interface ReadPlatformFeedbackAttachmentUseCase {
    PlatformFeedbackAttachmentContent readPlatformFeedbackAttachment(ReadPlatformFeedbackAttachmentCommand command);
}
