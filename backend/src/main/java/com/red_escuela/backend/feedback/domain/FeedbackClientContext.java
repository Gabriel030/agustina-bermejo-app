package com.red_escuela.backend.feedback.domain;

public record FeedbackClientContext(String viewport, Integer dpr, Boolean pwa, String theme, Boolean online, String browser, String appVersion) {

    public static FeedbackClientContext empty() {
        return new FeedbackClientContext(null, null, null, null, null, null, null);
    }
}
