package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackInbox;

public interface ListPlatformFeedbackUseCase {
    PlatformFeedbackInbox listPlatformFeedback(ListPlatformFeedbackCommand command);
}
