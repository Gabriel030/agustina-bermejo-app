package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackDetail;

import java.util.UUID;

public interface GetPlatformFeedbackDetailUseCase {
    PlatformFeedbackDetail getPlatformFeedbackDetail(UUID feedbackId);
}
