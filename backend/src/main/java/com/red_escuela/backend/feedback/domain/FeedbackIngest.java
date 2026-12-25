package com.red_escuela.backend.feedback.domain;

import java.time.Instant;
import java.util.List;

public record FeedbackIngest(Instant submittedAt, String activeRole, String reporterName, String reporterEmail, String title, String detail,
                             boolean aboutScreen, String screenPattern, String screenName, String appVersion, String backendVersion,
                             String clientContextJson, String recentErrorsJson, List<ExpectedFeedbackAttachment> attachments) {
}
