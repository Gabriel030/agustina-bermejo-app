package com.red_escuela.backend.feedback.dto;

public record FeedbackConfigResponse(boolean enabled, int maxImages, long maxImageBytes, long maxTotalBytes, int titleMax, int detailMax) {
}
