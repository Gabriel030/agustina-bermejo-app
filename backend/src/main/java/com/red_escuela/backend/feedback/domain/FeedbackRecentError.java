package com.red_escuela.backend.feedback.domain;

public record FeedbackRecentError(String at, String scope, String name, String message, Integer status, String code, String requestId) {
}
