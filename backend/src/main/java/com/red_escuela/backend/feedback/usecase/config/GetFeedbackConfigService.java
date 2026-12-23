package com.red_escuela.backend.feedback.usecase.config;

import com.red_escuela.backend.feedback.dto.FeedbackConfigResponse;
import com.red_escuela.backend.feedback.policy.FeedbackSubmissionPolicy;
import com.red_escuela.backend.feedback.specialist.FeedbackSettings;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetFeedbackConfigService implements GetFeedbackConfigUseCase {

    private final FeedbackSettings feedbackSettings;

    public GetFeedbackConfigService(FeedbackSettings feedbackSettings) {
        this.feedbackSettings = feedbackSettings;
    }

    @Override
    public FeedbackConfigResponse getFeedbackConfig() {
        return new FeedbackConfigResponse(feedbackSettings.isEnabled(), FeedbackSubmissionPolicy.MAX_IMAGES, FeedbackSubmissionPolicy.MAX_IMAGE_BYTES,
                FeedbackSubmissionPolicy.MAX_TOTAL_BYTES, FeedbackSubmissionPolicy.TITLE_MAX, FeedbackSubmissionPolicy.DETAIL_MAX);
    }
}
