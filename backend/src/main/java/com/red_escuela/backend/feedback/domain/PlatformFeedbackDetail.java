package com.red_escuela.backend.feedback.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PlatformFeedbackDetail(UUID id, Long instituteId, String instituteName, String environment, PlatformFeedbackStatus status,
                                     String title, String detail, String activeRole, boolean aboutScreen, String screenPattern,
                                     String screenName, String reporterName, String reporterEmail, FeedbackClientContext clientContext,
                                     List<FeedbackRecentError> recentErrors, String appVersion, String backendVersion, Instant submittedAt,
                                     Instant receivedAt, Instant statusChangedAt, List<PlatformFeedbackAttachmentView> attachments,
                                     List<PlatformFeedbackNoteView> notes) {
}
