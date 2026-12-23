package com.red_escuela.backend.feedback.usecase.submission;

import com.red_escuela.backend.feedback.domain.FeedbackSubmissionReceipt;

public interface SubmitFeedbackUseCase {

    FeedbackSubmissionReceipt submitFeedback(SubmitFeedbackCommand command);
}
