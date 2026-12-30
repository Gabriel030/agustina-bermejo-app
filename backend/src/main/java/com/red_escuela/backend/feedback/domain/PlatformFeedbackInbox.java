package com.red_escuela.backend.feedback.domain;

import java.util.List;
import java.util.Map;

public record PlatformFeedbackInbox(List<PlatformFeedbackSummary> items, int page, int size, int totalPages, long totalCount,
                                    Map<PlatformFeedbackStatus, Long> countsByStatus, PlatformFeedbackFacets facets) {
}
