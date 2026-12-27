package com.red_escuela.backend.shared.storage;

public record StoredFeedbackImage(String relativePath, String contentType, int sizeBytes, String sha256) {
}
