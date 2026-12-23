package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.FeedbackClientContext;
import com.red_escuela.backend.feedback.domain.FeedbackRecentError;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record SubmitFeedbackRequest(
        String title,
        String detail,
        String activeRole,
        Boolean aboutScreen,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String screenPattern,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String screenName,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) FeedbackClientContext clientContext,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<FeedbackRecentError> recentErrors) {
}
