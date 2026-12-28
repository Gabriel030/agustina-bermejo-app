package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackInbox;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;

import java.util.List;
import java.util.Map;

public record PlatformFeedbackPageResponse(List<PlatformFeedbackItemResponse> items, int page, int size, int totalPages, long totalCount,
                                           Map<PlatformFeedbackStatus, Long> counts, PlatformFeedbackFacetsResponse facets) {

    public static PlatformFeedbackPageResponse of(PlatformFeedbackInbox inbox) {
        List<PlatformFeedbackItemResponse> items = inbox.items().stream().map(PlatformFeedbackItemResponse::of).toList();
        return new PlatformFeedbackPageResponse(items, inbox.page(), inbox.size(), inbox.totalPages(), inbox.totalCount(), inbox.countsByStatus(),
                PlatformFeedbackFacetsResponse.of(inbox.facets()));
    }
}
