package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackDetail;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackDetailReader;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackSeenMarker;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.UUID;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class GetPlatformFeedbackDetailService implements GetPlatformFeedbackDetailUseCase {

    private final PlatformFeedbackSeenMarker platformFeedbackSeenMarker;
    private final PlatformFeedbackDetailReader platformFeedbackDetailReader;

    public GetPlatformFeedbackDetailService(PlatformFeedbackSeenMarker platformFeedbackSeenMarker, PlatformFeedbackDetailReader platformFeedbackDetailReader) {
        this.platformFeedbackSeenMarker = platformFeedbackSeenMarker;
        this.platformFeedbackDetailReader = platformFeedbackDetailReader;
    }

    @Override
    public PlatformFeedbackDetail getPlatformFeedbackDetail(UUID feedbackId) {
        platformFeedbackSeenMarker.markSeenWhenNew(feedbackId);
        return platformFeedbackDetailReader.readDetail(feedbackId);
    }
}
