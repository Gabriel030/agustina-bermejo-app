package com.red_escuela.backend.feedback.domain;

public record PlatformFeedbackCsvExport(byte[] content, int rows, boolean truncated) {
}
