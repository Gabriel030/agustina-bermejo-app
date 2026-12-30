package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.FeedbackClientContext;
import com.red_escuela.backend.feedback.domain.FeedbackRecentError;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackDetail;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PlatformFeedbackDetailResponse(UUID id, Long instituteId, String instituteName, String environment, PlatformFeedbackStatus status,
                                             String title, String detail, String activeRole, boolean aboutScreen, String screenPattern,
                                             String screenName, String reporterName, String reporterEmail, FeedbackClientContext clientContext,
                                             List<FeedbackRecentError> recentErrors, String appVersion, String backendVersion, Instant submittedAt,
                                             Instant receivedAt, Instant statusChangedAt, List<PlatformFeedbackAttachmentResponse> attachments,
                                             List<PlatformFeedbackNoteResponse> notes) {

    public static PlatformFeedbackDetailResponse of(PlatformFeedbackDetail detail) {
        List<PlatformFeedbackAttachmentResponse> attachments = detail.attachments().stream().map(PlatformFeedbackAttachmentResponse::of).toList();
        List<PlatformFeedbackNoteResponse> notes = detail.notes().stream().map(PlatformFeedbackNoteResponse::of).toList();
        return new PlatformFeedbackDetailResponse(detail.id(), detail.instituteId(), detail.instituteName(), detail.environment(), detail.status(),
                detail.title(), detail.detail(), detail.activeRole(), detail.aboutScreen(), detail.screenPattern(), detail.screenName(),
                detail.reporterName(), detail.reporterEmail(), detail.clientContext(), detail.recentErrors(), detail.appVersion(),
                detail.backendVersion(), detail.submittedAt(), detail.receivedAt(), detail.statusChangedAt(), attachments, notes);
    }
}
