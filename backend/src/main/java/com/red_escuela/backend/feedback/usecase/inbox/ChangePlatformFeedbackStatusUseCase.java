package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatusChange;

public interface ChangePlatformFeedbackStatusUseCase {
    PlatformFeedbackStatusChange changePlatformFeedbackStatus(ChangePlatformFeedbackStatusCommand command);
}
