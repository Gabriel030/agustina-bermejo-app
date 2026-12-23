package com.red_escuela.backend.feedback.domain;

import java.util.List;

public record FeedbackDraft(String title, String detail, String activeRole, boolean aboutScreen, String screenPattern, String screenName,
                            FeedbackClientContext clientContext, List<FeedbackRecentError> recentErrors) {
}
